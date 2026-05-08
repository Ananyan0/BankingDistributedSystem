package com.banking.transactionservice.event;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferCompletedEvent(

        UUID transactionId,
        UUID initiatedByUserId,
        String sourceAccountNumber,
        String destinationAccountNumber,
        BigDecimal amount,
        String currency,
        String occurredAt
) {}
