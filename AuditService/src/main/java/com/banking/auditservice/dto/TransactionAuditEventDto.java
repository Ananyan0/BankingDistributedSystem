package com.banking.auditservice.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransactionAuditEventDto(
        UUID transactionId,
        UUID initiatedByUserId,
        String sourceAccountNumber,
        String destinationAccountNumber,
        BigDecimal amount,
        String currency,
        String failureReason,
        String occurredAt
) {}
