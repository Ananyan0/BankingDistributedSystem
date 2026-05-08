package com.banking.transactionservice.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(

        UUID id,
        String accountNumber,
        UUID userId,
        String currency,
        BigDecimal balance,
        String status,
        String accountType
) {}
