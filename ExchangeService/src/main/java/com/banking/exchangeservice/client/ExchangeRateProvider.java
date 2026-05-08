package com.banking.exchangeservice.client;

import com.banking.exchangeservice.dto.FxRateResponse;

import java.math.BigDecimal;

public interface ExchangeRateProvider {

    FxRateResponse fetchRate(String fromCurrency, String toCurrency, BigDecimal amount);
}
