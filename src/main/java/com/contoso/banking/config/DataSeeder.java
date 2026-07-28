package com.contoso.banking.config;

import com.contoso.banking.domain.Account;
import com.contoso.banking.domain.AccountStatus;
import com.contoso.banking.domain.User;
import com.contoso.banking.repository.AccountRepository;
import com.contoso.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

@Component
@Profile("local")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase("demo@contosobank.com")) {
            return;
        }

        User user = User.builder()
            .fullName("Demo Customer")
            .email("demo@contosobank.com")
            .passwordHash(passwordEncoder.encode("Demo@12345"))
            .roles(Set.of("ROLE_CUSTOMER"))
            .enabled(true)
            .createdAt(Instant.now())
            .build();

        userRepository.save(user);

        accountRepository.save(Account.builder()
            .accountNumber("100000000001")
            .accountName("Everyday Checking")
            .currency("USD")
            .balance(new BigDecimal("12500.00"))
            .status(AccountStatus.ACTIVE)
            .owner(user)
            .createdAt(Instant.now())
            .build());

        accountRepository.save(Account.builder()
            .accountNumber("100000000002")
            .accountName("Savings")
            .currency("USD")
            .balance(new BigDecimal("32000.00"))
            .status(AccountStatus.ACTIVE)
            .owner(user)
            .createdAt(Instant.now())
            .build());
    }
}
