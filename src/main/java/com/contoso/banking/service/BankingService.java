package com.contoso.banking.service;

import com.contoso.banking.domain.*;
import com.contoso.banking.dto.BankingDtos.*;
import com.contoso.banking.exception.BadRequestException;
import com.contoso.banking.exception.ConflictException;
import com.contoso.banking.exception.ForbiddenException;
import com.contoso.banking.exception.NotFoundException;
import com.contoso.banking.repository.AccountRepository;
import com.contoso.banking.repository.BankTransactionRepository;
import com.contoso.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BankingService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccounts(String email) {
        return accountRepository.findAllByOwnerEmail(email).stream()
            .map(this::toAccountResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public AccountDetailsResponse getAccount(String email, Long accountId) {
        Account account = accountRepository.findDetailedById(accountId)
            .orElseThrow(() -> new NotFoundException("Account not found"));
        ensureOwner(account, email);

        List<TransactionResponse> transactions = transactionRepository
            .findByAccountIdOrderByCreatedAtDesc(accountId, PageRequest.of(0, 50))
            .stream()
            .map(this::toTransactionResponse)
            .toList();

        return new AccountDetailsResponse(toAccountResponse(account), transactions);
    }

    @Transactional
    public TransferResponse transfer(String email, String idempotencyKey, TransferRequest request) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String debitReference = normalizedKey + "-D";
        String creditReference = normalizedKey + "-C";

        if (transactionRepository.existsByReference(debitReference)) {
            throw new ConflictException("This transfer request has already been processed");
        }

        Account destinationLookup = accountRepository.findByAccountNumber(request.toAccountNumber().trim())
            .orElseThrow(() -> new NotFoundException("Destination account not found"));

        if (request.fromAccountId().equals(destinationLookup.getId())) {
            throw new BadRequestException("Source and destination accounts must be different");
        }

        // Lock in stable ID order to reduce deadlock risk.
        List<Long> ids = List.of(request.fromAccountId(), destinationLookup.getId()).stream()
            .sorted(Comparator.naturalOrder())
            .toList();

        Account first = accountRepository.findByIdForUpdate(ids.get(0))
            .orElseThrow(() -> new NotFoundException("Account not found"));
        Account second = accountRepository.findByIdForUpdate(ids.get(1))
            .orElseThrow(() -> new NotFoundException("Account not found"));

        Account source = first.getId().equals(request.fromAccountId()) ? first : second;
        Account destination = first.getId().equals(destinationLookup.getId()) ? first : second;

        ensureOwner(source, email);
        ensureActive(source);
        ensureActive(destination);

        if (!source.getCurrency().equals(destination.getCurrency())) {
            throw new BadRequestException("Cross-currency transfers are not supported");
        }

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_EVEN);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Transfer amount must be greater than zero");
        }
        if (source.getBalance().compareTo(amount) < 0) {
            throw new BadRequestException("Insufficient funds");
        }

        source.setBalance(source.getBalance().subtract(amount));
        destination.setBalance(destination.getBalance().add(amount));

        String transferId = UUID.randomUUID().toString();
        Instant completedAt = Instant.now();

        BankTransaction debit = BankTransaction.builder()
            .id(UUID.randomUUID())
            .reference(debitReference)
            .transferGroupId(transferId)
            .type(TransactionType.TRANSFER_DEBIT)
            .amount(amount.negate())
            .balanceAfter(source.getBalance())
            .currency(source.getCurrency())
            .description(request.description().trim())
            .account(source)
            .createdAt(completedAt)
            .build();

        BankTransaction credit = BankTransaction.builder()
            .id(UUID.randomUUID())
            .reference(creditReference)
            .transferGroupId(transferId)
            .type(TransactionType.TRANSFER_CREDIT)
            .amount(amount)
            .balanceAfter(destination.getBalance())
            .currency(destination.getCurrency())
            .description(request.description().trim())
            .account(destination)
            .createdAt(completedAt)
            .build();

        accountRepository.save(source);
        accountRepository.save(destination);
        transactionRepository.saveAll(List.of(debit, credit));

        auditService.record(
            email, "FUNDS_TRANSFER", "ACCOUNT", source.getId().toString(),
            "SUCCESS", "TransferId=" + transferId
        );

        return new TransferResponse(
            transferId,
            debitReference,
            creditReference,
            amount,
            source.getCurrency(),
            source.getBalance(),
            completedAt
        );
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new NotFoundException("User not found"));
        return new ProfileResponse(user.getFullName(), user.getEmail());
    }

    private void ensureOwner(Account account, String email) {
        if (!account.getOwner().getEmail().equalsIgnoreCase(email)) {
            throw new ForbiddenException("You are not authorized to access this account");
        }
    }

    private void ensureActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Account is not active");
        }
    }

    private String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank() || key.length() > 64) {
            throw new BadRequestException("A valid Idempotency-Key header is required");
        }
        if (!key.matches("^[A-Za-z0-9._-]+$")) {
            throw new BadRequestException("Idempotency-Key contains unsupported characters");
        }
        return key;
    }

    private AccountResponse toAccountResponse(Account account) {
        return new AccountResponse(
            account.getId(),
            maskAccountNumber(account.getAccountNumber()),
            account.getAccountName(),
            account.getCurrency(),
            account.getBalance(),
            account.getStatus().name()
        );
    }

    private TransactionResponse toTransactionResponse(BankTransaction transaction) {
        return new TransactionResponse(
            transaction.getId(),
            transaction.getReference(),
            transaction.getType().name(),
            transaction.getAmount(),
            transaction.getBalanceAfter(),
            transaction.getCurrency(),
            transaction.getDescription(),
            transaction.getCreatedAt()
        );
    }

    private String maskAccountNumber(String accountNumber) {
        return "•••• " + accountNumber.substring(Math.max(0, accountNumber.length() - 4));
    }
}
