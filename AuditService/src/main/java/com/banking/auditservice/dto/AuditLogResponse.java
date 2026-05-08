package com.banking.auditservice.dto;

import com.banking.auditservice.enums.AuditStatus;
import com.banking.auditservice.enums.EventType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        String idempotencyKey,
        @Schema(description = "Type of audited event", implementation = EventType.class, enumAsRef = true)
        EventType eventType,
        UUID referenceId,
        UUID employeeId,
        String currencyIn,
        BigDecimal amountIn,
        String currencyOut,
        BigDecimal amountOut,
        BigDecimal appliedRate,
        String s3ReceiptUrl,
        @Schema(description = "Audit processing status", implementation = AuditStatus.class, enumAsRef = true)
        AuditStatus status,
        String processingNote,
        OffsetDateTime createdAt
) {}
