package com.banking.auditservice.consumer;

import com.banking.auditservice.dto.TransactionAuditEventDto;
import com.banking.auditservice.entity.AuditLog;
import com.banking.auditservice.entity.DailyCurrencySummary;
import com.banking.auditservice.enums.AuditStatus;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.enums.EventType;
import com.banking.auditservice.repository.AuditLogRepository;
import com.banking.auditservice.repository.DailyCurrencySummaryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionAuditConsumer {

    private final AuditLogRepository auditLogRepository;
    private final DailyCurrencySummaryRepository dailyCurrencySummaryRepository;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    private Counter eventsReceived;
    private Counter eventsProcessed;
    private Counter eventsDuplicate;
    private Counter eventsFailed;

    @PostConstruct
    public void initMetrics() {
        eventsReceived = Counter.builder("audit_transaction_events_received_total")
                .description("Total transaction audit events received from Kafka")
                .register(meterRegistry);
        eventsProcessed = Counter.builder("audit_transaction_events_processed_total")
                .description("Total transaction audit events successfully persisted")
                .register(meterRegistry);
        eventsDuplicate = Counter.builder("audit_transaction_events_duplicate_total")
                .description("Total duplicate transaction events skipped")
                .register(meterRegistry);
        eventsFailed = Counter.builder("audit_transaction_events_failed_total")
                .description("Total transaction audit events that failed processing")
                .register(meterRegistry);
    }

    @KafkaListener(
            topics = "${kafka.topics.transactions-completed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeCompleted(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String rawPayload = record.value();
        eventsReceived.increment();

        try {
            TransactionAuditEventDto event = objectMapper.readValue(
                    rawPayload, TransactionAuditEventDto.class);

            String idempotencyKey = "transaction-" + event.transactionId();
            if (auditLogRepository.existsByIdempotencyKey(idempotencyKey)) {
                log.warn("Duplicate transaction event skipped: idempotencyKey={}", idempotencyKey);
                eventsDuplicate.increment();
                return;
            }

            AuditLog auditLog = AuditLog.builder()
                    .idempotencyKey(idempotencyKey)
                    .eventType(EventType.TRANSACTION_COMPLETED)
                    .rawPayload(rawPayload)
                    .referenceId(event.transactionId())
                    .currencyIn(Currency.valueOf(event.currency()))
                    .amountIn(event.amount())
                    .currencyOut(Currency.valueOf(event.currency()))
                    .amountOut(event.amount())
                    .status(AuditStatus.PROCESSED)
                    .build();
            auditLogRepository.save(auditLog);
            eventsProcessed.increment();

            updateTransactionDailySummary(event);

            log.info("Transaction audit event processed: id={}", event.transactionId());

        } catch (Exception e) {
            log.error("Failed to process transaction audit event: {}", e.getMessage(), e);
            eventsFailed.increment();
        } finally {
            ack.acknowledge();
        }
    }

    @KafkaListener(
            topics = "${kafka.topics.transactions-failed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeFailed(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String rawPayload = record.value();
        eventsReceived.increment();

        try {
            TransactionAuditEventDto event = objectMapper.readValue(
                    rawPayload, TransactionAuditEventDto.class);

            String idempotencyKey = "transaction-failed-" + event.transactionId();
            if (auditLogRepository.existsByIdempotencyKey(idempotencyKey)) {
                log.warn("Duplicate failed-transaction event skipped: idempotencyKey={}", idempotencyKey);
                eventsDuplicate.increment();
                return;
            }

            AuditLog auditLog = AuditLog.builder()
                    .idempotencyKey(idempotencyKey)
                    .eventType(EventType.TRANSACTION_FAILED)
                    .rawPayload(rawPayload)
                    .referenceId(event.transactionId())
                    .currencyIn(Currency.valueOf(event.currency()))
                    .amountIn(event.amount())
                    .currencyOut(Currency.valueOf(event.currency()))
                    .amountOut(event.amount())
                    .processingNote(event.failureReason())
                    .status(AuditStatus.PROCESSED)
                    .build();
            auditLogRepository.save(auditLog);
            eventsProcessed.increment();

            log.info("Failed transaction audit event processed: id={}, reason={}",
                    event.transactionId(), event.failureReason());

        } catch (Exception e) {
            log.error("Failed to process failed-transaction audit event: {}", e.getMessage(), e);
            eventsFailed.increment();
        } finally {
            ack.acknowledge();
        }
    }

    private void updateTransactionDailySummary(TransactionAuditEventDto event) {
        LocalDate today = LocalDate.now();
        Currency currency = Currency.valueOf(event.currency());

        DailyCurrencySummary summary = dailyCurrencySummaryRepository
                .findBySummaryDateAndCurrencyAndEventType(today, currency, EventType.TRANSACTION_COMPLETED)
                .orElseGet(() -> DailyCurrencySummary.builder()
                        .summaryDate(today)
                        .currency(currency)
                        .eventType(EventType.TRANSACTION_COMPLETED)
                        .totalInflow(BigDecimal.ZERO)
                        .totalOutflow(BigDecimal.ZERO)
                        .transactionCount(0L)
                        .build());

        summary.setTotalInflow(summary.getTotalInflow().add(event.amount()));
        summary.setTotalOutflow(summary.getTotalOutflow().add(event.amount()));
        summary.setTransactionCount(summary.getTransactionCount() + 1);
        dailyCurrencySummaryRepository.save(summary);
    }
}
