package com.banking.transactionservice.service;

import com.banking.transactionservice.entity.OutboxEvent;
import com.banking.transactionservice.entity.Transaction;
import com.banking.transactionservice.event.TransferCompletedEvent;
import com.banking.transactionservice.event.TransferFailedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class OutboxEventFactory {

    private final ObjectMapper objectMapper;

    @Value("${kafka.topic.transfer-completed}")
    private String transferCompletedTopic;

    @Value("${kafka.topic.transfer-failed}")
    private String transferFailedTopic;

    public OutboxEvent buildTransferCompletedEvent(Transaction transaction) {
        TransferCompletedEvent event = new TransferCompletedEvent(
                transaction.getId(),
                transaction.getInitiatedByUserId(),
                transaction.getSourceAccountNumber(),
                transaction.getDestinationAccountNumber(),
                transaction.getAmount(),
                transaction.getCurrency().name(),
                OffsetDateTime.now().toString()
        );

        String json = serialise(event);

        return OutboxEvent.builder()
                .eventType("TransferCompleted")
                .aggregateId(transaction.getId())
                .topic(transferCompletedTopic)
                .payload(json)
                .published(false)
                .retryCount(0)
                .build();
    }

    public OutboxEvent buildTransferFailedEvent(Transaction transaction) {
        TransferFailedEvent event = new TransferFailedEvent(
                transaction.getId(),
                transaction.getInitiatedByUserId(),
                transaction.getSourceAccountNumber(),
                transaction.getDestinationAccountNumber(),
                transaction.getAmount(),
                transaction.getCurrency().name(),
                transaction.getFailureReason(),
                OffsetDateTime.now().toString()
        );

        String json = serialise(event);

        return OutboxEvent.builder()
                .eventType("TransferFailed")
                .aggregateId(transaction.getId())
                .topic(transferFailedTopic)
                .payload(json)
                .published(false)
                .retryCount(0)
                .build();
    }

    private String serialise(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialise outbox event payload", e);
        }
    }
}
