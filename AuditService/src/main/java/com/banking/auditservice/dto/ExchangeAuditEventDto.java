package com.banking.auditservice.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ExchangeAuditEventDto(
        UUID exchangeId,
        UUID employeeId,
        String currencyIn,
        BigDecimal amountIn,
        String currencyOut,
        BigDecimal amountOut,
        BigDecimal appliedRate,
        String occurredAt
) {}
