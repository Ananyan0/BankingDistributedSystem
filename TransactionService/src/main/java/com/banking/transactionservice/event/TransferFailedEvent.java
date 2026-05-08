package com.banking.transactionservice.event;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferFailedEvent(

        UUID transactionId,
        UUID initiatedByUserId,
        String sourceAccountNumber,
        String destinationAccountNumber,
        BigDecimal amount,
        String currency,
        String failureReason,
        String occurredAt
) {}
