package com.banking.exchangeservice.service.serviceInterface;

import com.banking.exchangeservice.dto.FxRateResponse;

import java.math.BigDecimal;

public interface ExchangeRateService {

    BigDecimal getRate(String fromCurrency, String toCurrency);

    FxRateResponse getQuote(String fromCurrency, String toCurrency, BigDecimal amount);

    BigDecimal calculateAmountOut(BigDecimal amountIn, BigDecimal rate);
}
