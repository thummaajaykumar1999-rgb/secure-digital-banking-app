package com.contoso.banking.service;

import com.contoso.banking.domain.Account;
import com.contoso.banking.domain.AccountStatus;
import com.contoso.banking.domain.User;
import com.contoso.banking.dto.AuthDtos.AuthResponse;
import com.contoso.banking.dto.AuthDtos.LoginRequest;
import com.contoso.banking.dto.AuthDtos.RegisterRequest;
import com.contoso.banking.exception.ConflictException;
import com.contoso.banking.repository.AccountRepository;
import com.contoso.banking.repository.UserRepository;
import com.contoso.banking.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account already exists for this email");
        }

        User user = User.builder()
            .fullName(request.fullName().trim())
            .email(email)
            .passwordHash(passwordEncoder.encode(request.password()))
            .roles(Set.of("ROLE_CUSTOMER"))
            .enabled(true)
            .createdAt(Instant.now())
            .build();

        userRepository.save(user);

        Account account = Account.builder()
            .accountNumber(generateAccountNumber())
            .accountName("Everyday Checking")
            .currency("USD")
            .balance(BigDecimal.ZERO.setScale(2))
            .status(AccountStatus.ACTIVE)
            .owner(user)
            .createdAt(Instant.now())
            .build();

        accountRepository.save(account);
        auditService.record(email, "USER_REGISTERED", "USER", user.getId().toString(), "SUCCESS", null);
        return tokenFor(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();
        auditService.record(email, "USER_LOGIN", "USER", user.getId().toString(), "SUCCESS", null);
        return tokenFor(user);
    }

    private AuthResponse tokenFor(User user) {
        UserDetails details = userDetailsService.loadUserByUsername(user.getEmail());
        return new AuthResponse(
            jwtService.generateToken(details, user.getFullName()),
            "Bearer",
            jwtService.getExpirationSeconds(),
            user.getFullName(),
            user.getEmail()
        );
    }

    private String generateAccountNumber() {
        for (int attempt = 0; attempt < 10; attempt++) {
            long suffix = 100_000_000_000L + Math.abs(secureRandom.nextLong() % 900_000_000_000L);
            String candidate = Long.toString(suffix);
            if (accountRepository.findByAccountNumber(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate account number");
    }
}
