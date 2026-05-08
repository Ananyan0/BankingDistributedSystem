package com.banking.exchangeservice.dto;

import java.math.BigDecimal;
import java.util.Map;

public record FxRateResponse(

        BigDecimal amount,
        String base,
        String date,
        Map<String, BigDecimal> rates
) {}
