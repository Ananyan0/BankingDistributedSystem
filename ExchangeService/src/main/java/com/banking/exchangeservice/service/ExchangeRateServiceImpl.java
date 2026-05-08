package com.banking.exchangeservice.service;

import com.banking.exchangeservice.client.ExchangeRateProvider;
import com.banking.exchangeservice.dto.FxRateResponse;
import com.banking.exchangeservice.service.serviceInterface.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private final ExchangeRateProvider exchangeRateProvider;

    @Value("${fx.rate.cache-ttl-ms:60000}")
    private long cacheTtlMs;

    private final ConcurrentHashMap<String, CachedRate> cache = new ConcurrentHashMap<>();

    private record CachedRate(BigDecimal rate, FxRateResponse response, long expiresAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    @Override
    public BigDecimal getRate(String fromCurrency, String toCurrency) {
        String key = fromCurrency + "_" + toCurrency;
        CachedRate cached = cache.get(key);
        if (cached != null && !cached.isExpired()) {
            return cached.rate();
        }
        FxRateResponse resp = exchangeRateProvider.fetchRate(fromCurrency, toCurrency, BigDecimal.ONE);
        BigDecimal rate = resp.rates().get(toCurrency).setScale(8, RoundingMode.HALF_UP);
        cache.put(key, new CachedRate(rate, resp, System.currentTimeMillis() + cacheTtlMs));
        log.info("Rate cached: 1 {} = {} {} (TTL {}ms)", fromCurrency, rate, toCurrency, cacheTtlMs);
        return rate;
    }

    @Override
    public FxRateResponse getQuote(String fromCurrency, String toCurrency, BigDecimal amount) {
        BigDecimal rate = getRate(fromCurrency, toCurrency);
        BigDecimal amountOut = calculateAmountOut(amount, rate);
        CachedRate cached = cache.get(fromCurrency + "_" + toCurrency);
        return new FxRateResponse(
                amount,
                fromCurrency,
                cached != null ? cached.response().date() : "N/A",
                Map.of(toCurrency, amountOut));
    }

    @Override
    public BigDecimal calculateAmountOut(BigDecimal amountIn, BigDecimal rate) {
        return amountIn.multiply(rate).setScale(4, RoundingMode.HALF_UP);
    }
}
