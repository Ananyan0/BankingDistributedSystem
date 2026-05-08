package com.banking.exchangeservice.event;

import java.math.BigDecimal;
import java.util.UUID;

public record ExchangeAuditEvent(

        UUID exchangeId,
        UUID employeeId,
        String currencyIn,
        BigDecimal amountIn,
        String currencyOut,
        BigDecimal amountOut,
        BigDecimal appliedRate,
        String occurredAt
) {}
