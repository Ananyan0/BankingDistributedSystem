package com.banking.exchangeservice.service.serviceInterface;

import com.banking.exchangeservice.dto.ExchangeRequest;
import com.banking.exchangeservice.dto.ExchangeResponse;
import com.banking.exchangeservice.dto.QuoteResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.UUID;

public interface ExchangeService {

    ExchangeResponse recordExchange(UUID employeeId, ExchangeRequest request);

    QuoteResponse getQuote(String from, String to, BigDecimal amount);

    ExchangeResponse getExchange(UUID id, UUID employeeId, String role);

    Page<ExchangeResponse> getMyExchanges(UUID employeeId, Pageable pageable);

    Page<ExchangeResponse> getAllExchanges(Pageable pageable);
}
