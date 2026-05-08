package com.banking.auditservice.dto;

import com.banking.auditservice.enums.EventType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySummaryResponse(
        LocalDate summaryDate,
        String currency,
        @Schema(description = "Type of audited event", implementation = EventType.class, enumAsRef = true)
        EventType eventType,
        BigDecimal totalInflow,
        BigDecimal totalOutflow,
        long transactionCount
) {}
