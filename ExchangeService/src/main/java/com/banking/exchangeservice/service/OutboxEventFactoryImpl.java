package com.banking.exchangeservice.service;

import com.banking.exchangeservice.entity.Exchange;
import com.banking.exchangeservice.entity.OutboxEvent;
import com.banking.exchangeservice.event.ExchangeAuditEvent;
import com.banking.exchangeservice.service.serviceInterface.OutboxEventFactory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class OutboxEventFactoryImpl implements OutboxEventFactory {

    private final ObjectMapper objectMapper;

    @Value("${kafka.topic.audit-exchange}")
    private String auditExchangeTopic;

    @Override
    public OutboxEvent buildExchangeCompletedEvent(Exchange exchange) {
        return buildEvent(exchange, "ExchangeCompleted");
    }

    @Override
    public OutboxEvent buildExchangeFailedEvent(Exchange exchange) {
        return buildEvent(exchange, "ExchangeFailed");
    }

    private OutboxEvent buildEvent(Exchange exchange, String eventType) {
        ExchangeAuditEvent auditEvent = new ExchangeAuditEvent(
                exchange.getId(),
                exchange.getEmployeeId(),
                exchange.getCurrencyIn().name(),
                exchange.getAmountIn(),
                exchange.getCurrencyOut().name(),
                exchange.getAmountOut(),
                exchange.getAppliedRate(),
                OffsetDateTime.now().toString());

        String json;
        try {
            json = objectMapper.writeValueAsString(auditEvent);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialise outbox event payload", e);
        }

        return OutboxEvent.builder()
                .eventType(eventType)
                .aggregateId(exchange.getId())
                .topic(auditExchangeTopic)
                .payload(json)
                .published(false)
                .retryCount(0)
                .build();
    }
}
