package com.contoso.banking.controller;

import com.contoso.banking.dto.BankingDtos.*;
import com.contoso.banking.service.BankingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BankingController {

    private final BankingService bankingService;

    @GetMapping("/profile")
    public ProfileResponse profile(Authentication authentication) {
        return bankingService.getProfile(authentication.getName());
    }

    @GetMapping("/accounts")
    public List<AccountResponse> accounts(Authentication authentication) {
        return bankingService.getAccounts(authentication.getName());
    }

    @GetMapping("/accounts/{accountId}")
    public AccountDetailsResponse account(Authentication authentication,
                                          @PathVariable Long accountId) {
        return bankingService.getAccount(authentication.getName(), accountId);
    }

    @PostMapping("/transfers")
    public TransferResponse transfer(Authentication authentication,
                                     @RequestHeader("Idempotency-Key") String idempotencyKey,
                                     @Valid @RequestBody TransferRequest request) {
        return bankingService.transfer(authentication.getName(), idempotencyKey, request);
    }
}
