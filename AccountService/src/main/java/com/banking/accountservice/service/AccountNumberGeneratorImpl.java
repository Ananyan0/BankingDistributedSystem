package com.banking.accountservice.service;

import com.banking.accountservice.repository.AccountRepository;
import com.banking.accountservice.service.serviceInterface.AccountNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountNumberGeneratorImpl implements AccountNumberGenerator {

    private static final int MAX_ATTEMPTS = 3;
    private static final int DIGIT_COUNT = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;

    @Override
    public String generate(String currencyCode) {
        if (currencyCode == null || currencyCode.length() != 3) {
            throw new IllegalArgumentException("Currency code must be exactly 3 characters");
        }

        String prefix = "BNK" + currencyCode.toUpperCase();

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String candidate = prefix + generateDigits();
            if (!accountRepository.existsByAccountNumber(candidate)) {
                return candidate;
            }
            log.warn("Account number collision on attempt {}", attempt);
        }

        throw new IllegalStateException(
                "Failed to generate unique account number after 3 attempts");
    }

    private String generateDigits() {
        StringBuilder sb = new StringBuilder(DIGIT_COUNT);
        for (int i = 0; i < DIGIT_COUNT; i++) {
            sb.append(SECURE_RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
