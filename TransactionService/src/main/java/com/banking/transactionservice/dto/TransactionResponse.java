package com.banking.transactionservice.dto;

import com.banking.transactionservice.enums.Currency;
import com.banking.transactionservice.enums.TransactionStatus;
import com.banking.transactionservice.enums.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TransactionResponse(

        UUID id,
        String sourceAccountNumber,
        String destinationAccountNumber,
        UUID initiatedByUserId,
        BigDecimal amount,
        @Schema(description = "Transfer currency (ISO 4217)", implementation = Currency.class, enumAsRef = true)
        Currency currency,
        @Schema(description = "Current transaction status", implementation = TransactionStatus.class, enumAsRef = true)
        TransactionStatus status,
        @Schema(description = "Transaction type", implementation = TransactionType.class, enumAsRef = true)
        TransactionType type,
        String failureReason,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
