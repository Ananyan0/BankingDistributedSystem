package com.banking.exchangeservice.client;

import com.banking.exchangeservice.dto.FxRateResponse;
import com.banking.exchangeservice.exception.ExchangeRateUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

@Service
@Slf4j
public class FrankfurterExchangeRateProvider implements ExchangeRateProvider {

    private final RestClient restClient;

    public FrankfurterExchangeRateProvider(
            @Qualifier("fxApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public FxRateResponse fetchRate(String fromCurrency, String toCurrency, BigDecimal amount) {
        String path = "/v1/latest?from=" + fromCurrency
                + "&to=" + toCurrency
                + "&amount=" + amount.toPlainString();
        try {
            FxRateResponse response = restClient.get()
                    .uri(path)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        throw new ExchangeRateUnavailableException(
                                "Frankfurter API client error: " + res.getStatusCode());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new ExchangeRateUnavailableException(
                                "Frankfurter API server error: " + res.getStatusCode());
                    })
                    .body(FxRateResponse.class);

            if (response == null || response.rates() == null
                    || response.rates().get(toCurrency) == null) {
                throw new ExchangeRateUnavailableException(
                        "Frankfurter returned no rate for " + fromCurrency + "/" + toCurrency);
            }
            log.debug("Fetched rate: 1 {} = {} {}",
                    fromCurrency, response.rates().get(toCurrency), toCurrency);
            return response;

        } catch (ExchangeRateUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Frankfurter API call failed: {}", e.getMessage());
            throw new ExchangeRateUnavailableException(
                    "Exchange rate service temporarily unavailable: " + e.getMessage());
        }
    }
}
