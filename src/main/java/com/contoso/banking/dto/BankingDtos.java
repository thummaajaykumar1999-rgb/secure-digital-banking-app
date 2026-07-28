package com.contoso.banking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class BankingDtos {
    private BankingDtos() {}

    public record AccountResponse(
        Long id,
        String accountNumber,
        String accountName,
        String currency,
        BigDecimal balance,
        String status
    ) {}

    public record TransactionResponse(
        UUID id,
        String reference,
        String type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String currency,
        String description,
        Instant createdAt
    ) {}

    public record AccountDetailsResponse(
        AccountResponse account,
        List<TransactionResponse> transactions
    ) {}

    public record TransferRequest(
        @NotNull Long fromAccountId,
        @NotBlank @Size(max = 20) String toAccountNumber,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotBlank @Size(min = 3, max = 200) String description
    ) {}

    public record TransferResponse(
        String transferId,
        String debitReference,
        String creditReference,
        BigDecimal amount,
        String currency,
        BigDecimal sourceBalance,
        Instant completedAt
    ) {}

    public record ProfileResponse(String fullName, String email) {}
}
