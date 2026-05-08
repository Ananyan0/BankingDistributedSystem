package com.banking.exchangeservice.service;

import com.banking.exchangeservice.dto.ExchangeRequest;
import com.banking.exchangeservice.dto.ExchangeResponse;
import com.banking.exchangeservice.dto.QuoteResponse;
import com.banking.exchangeservice.entity.Exchange;
import com.banking.exchangeservice.enums.Currency;
import com.banking.exchangeservice.enums.ExchangeStatus;
import com.banking.exchangeservice.exception.ExchangeNotFoundException;
import com.banking.exchangeservice.exception.SameCurrencyException;
import com.banking.exchangeservice.mapper.ExchangeMapper;
import com.banking.exchangeservice.repository.ExchangeRepository;
import com.banking.exchangeservice.repository.OutboxEventRepository;
import com.banking.exchangeservice.service.serviceInterface.ExchangeRateService;
import com.banking.exchangeservice.service.serviceInterface.ExchangeService;
import com.banking.exchangeservice.service.serviceInterface.OutboxEventFactory;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ExchangeServiceImpl implements ExchangeService {

    private final ExchangeRepository exchangeRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ExchangeRateService exchangeRateService;
    private final OutboxEventFactory outboxEventFactory;
    private final ExchangeMapper exchangeMapper;
    private final MeterRegistry meterRegistry;

    @Value("${fx.rate.cache-ttl-ms:60000}")
    private long cacheTtlMs;

    private Counter recordedCounter;
    private Counter failedCounter;

    @PostConstruct
    public void initMetrics() {
        recordedCounter = meterRegistry.counter("exchanges_recorded_total");
        failedCounter = meterRegistry.counter("exchanges_failed_total");
    }

    @Override
    public QuoteResponse getQuote(String from, String to, BigDecimal amount) {
        if (from.equals(to)) {
            throw new SameCurrencyException("Currencies must differ");
        }
        BigDecimal rate = exchangeRateService.getRate(from, to);
        BigDecimal amountOut = exchangeRateService.calculateAmountOut(amount, rate);
        String date = exchangeRateService.getQuote(from, to, amount).date();

        return new QuoteResponse(
                Currency.valueOf(from),
                Currency.valueOf(to),
                amount,
                amountOut,
                rate,
                "Frankfurter / ECB",
                date,
                OffsetDateTime.now().plusNanos(cacheTtlMs * 1_000_000L));
    }

    @Override
    @Transactional
    public ExchangeResponse recordExchange(UUID employeeId, ExchangeRequest request) {
        if (request.currencyIn() == request.currencyOut()) {
            throw new SameCurrencyException("Currencies must differ");
        }

        BigDecimal rate = exchangeRateService.getRate(
                request.currencyIn().name(), request.currencyOut().name());
        BigDecimal amountOut = exchangeRateService.calculateAmountOut(request.amountIn(), rate);

        Exchange exchange = Exchange.builder()
                .employeeId(employeeId)
                .currencyIn(request.currencyIn())
                .amountIn(request.amountIn())
                .currencyOut(request.currencyOut())
                .amountOut(amountOut)
                .appliedRate(rate)
                .status(ExchangeStatus.PENDING)
                .build();

        exchange = exchangeRepository.save(exchange);

        exchange.setStatus(ExchangeStatus.COMPLETED);
        exchangeRepository.save(exchange);
        outboxEventRepository.save(outboxEventFactory.buildExchangeCompletedEvent(exchange));

        recordedCounter.increment();
        log.info("Exchange {} recorded by employee {} [{} {} -> {} {}]",
                exchange.getId(), employeeId,
                request.amountIn(), request.currencyIn(),
                amountOut, request.currencyOut());

        return exchangeMapper.toExchangeResponse(exchange);
    }

    @Override
    public ExchangeResponse getExchange(UUID id, UUID employeeId, String role) {
        Exchange exchange = exchangeRepository.findById(id)
                .orElseThrow(() -> new ExchangeNotFoundException("Exchange not found: " + id));

        if ("EMPLOYEE".equals(role) && !exchange.getEmployeeId().equals(employeeId)) {
            throw new AccessDeniedException("Exchange does not belong to requesting employee");
        }

        return exchangeMapper.toExchangeResponse(exchange);
    }

    @Override
    public Page<ExchangeResponse> getMyExchanges(UUID employeeId, Pageable pageable) {
        return exchangeRepository
                .findAllByEmployeeIdOrderByCreatedAtDesc(employeeId, pageable)
                .map(exchangeMapper::toExchangeResponse);
    }

    @Override
    public Page<ExchangeResponse> getAllExchanges(Pageable pageable) {
        return exchangeRepository
                .findAll(pageable)
                .map(exchangeMapper::toExchangeResponse);
    }
}
