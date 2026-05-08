package com.banking.auditservice.consumer;

import com.banking.auditservice.dto.ExchangeAuditEventDto;
import com.banking.auditservice.entity.AuditLog;
import com.banking.auditservice.entity.DailyCurrencySummary;
import com.banking.auditservice.enums.AuditStatus;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.enums.EventType;
import com.banking.auditservice.exception.DuplicateEventException;
import com.banking.auditservice.repository.AuditLogRepository;
import com.banking.auditservice.repository.DailyCurrencySummaryRepository;
import com.banking.auditservice.service.serviceInterface.PdfReceiptService;
import com.banking.auditservice.service.serviceInterface.S3StorageService;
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
public class ExchangeAuditConsumer {

    private final AuditLogRepository auditLogRepository;
    private final DailyCurrencySummaryRepository dailyCurrencySummaryRepository;
    private final PdfReceiptService pdfReceiptService;
    private final S3StorageService s3StorageService;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    private Counter eventsReceived;
    private Counter eventsProcessed;
    private Counter eventsDuplicate;
    private Counter eventsFailed;
    private Counter pdfGenerated;

    @PostConstruct
    public void initMetrics() {
        eventsReceived = Counter.builder("audit_exchange_events_received_total")
                .description("Total exchange audit events received from Kafka")
                .register(meterRegistry);
        eventsProcessed = Counter.builder("audit_exchange_events_processed_total")
                .description("Total exchange audit events successfully persisted")
                .register(meterRegistry);
        eventsDuplicate = Counter.builder("audit_exchange_events_duplicate_total")
                .description("Total duplicate exchange events skipped")
                .register(meterRegistry);
        eventsFailed = Counter.builder("audit_exchange_events_failed_total")
                .description("Total exchange audit events that failed processing")
                .register(meterRegistry);
        pdfGenerated = Counter.builder("audit_pdf_generated_total")
                .description("Total PDF receipts successfully generated and uploaded to S3")
                .register(meterRegistry);
    }

    @KafkaListener(
            topics = "${kafka.topics.audit-exchange}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String rawPayload = record.value();
        log.debug("Received exchange audit event: offset={}, partition={}",
                record.offset(), record.partition());
        eventsReceived.increment();

        try {
            ExchangeAuditEventDto event = objectMapper.readValue(rawPayload, ExchangeAuditEventDto.class);

            String idempotencyKey = "exchange-" + event.exchangeId();
            if (auditLogRepository.existsByIdempotencyKey(idempotencyKey)) {
                log.warn("Duplicate exchange event skipped: idempotencyKey={}", idempotencyKey);
                eventsDuplicate.increment();
                return;
            }

            AuditLog auditLog = AuditLog.builder()
                    .idempotencyKey(idempotencyKey)
                    .eventType(EventType.EXCHANGE_COMPLETED)
                    .rawPayload(rawPayload)
                    .referenceId(event.exchangeId())
                    .employeeId(event.employeeId())
                    .currencyIn(Currency.valueOf(event.currencyIn()))
                    .amountIn(event.amountIn())
                    .currencyOut(Currency.valueOf(event.currencyOut()))
                    .amountOut(event.amountOut())
                    .appliedRate(event.appliedRate())
                    .status(AuditStatus.PROCESSED)
                    .build();
            auditLog = auditLogRepository.save(auditLog);
            eventsProcessed.increment();

            updateDailySummary(event);

            byte[] pdfBytes = pdfReceiptService.generateExchangeReceipt(auditLog);

            String s3Key = "receipts/exchange-" + event.exchangeId() + ".pdf";
            String s3Url = s3StorageService.uploadPdf(s3Key, pdfBytes);
            pdfGenerated.increment();

            auditLog.setS3ReceiptUrl(s3Url);
            auditLogRepository.save(auditLog);

            log.info("Exchange audit event processed: id={}, s3Url={}", event.exchangeId(), s3Url);

        } catch (DuplicateEventException e) {
            log.warn("Duplicate detected at DB level: {}", e.getMessage());
            eventsDuplicate.increment();
        } catch (Exception e) {
            log.error("Failed to process exchange audit event: {}", e.getMessage(), e);
            eventsFailed.increment();

        } finally {
            ack.acknowledge();
        }
    }

    private void updateDailySummary(ExchangeAuditEventDto event) {
        LocalDate today = LocalDate.now();
        Currency currency = Currency.valueOf(event.currencyIn());

        DailyCurrencySummary summary = dailyCurrencySummaryRepository
                .findBySummaryDateAndCurrencyAndEventType(today, currency, EventType.EXCHANGE_COMPLETED)
                .orElseGet(() -> DailyCurrencySummary.builder()
                        .summaryDate(today)
                        .currency(currency)
                        .eventType(EventType.EXCHANGE_COMPLETED)
                        .totalInflow(BigDecimal.ZERO)
                        .totalOutflow(BigDecimal.ZERO)
                        .transactionCount(0L)
                        .build());

        summary.setTotalInflow(summary.getTotalInflow().add(event.amountIn()));
        summary.setTotalOutflow(summary.getTotalOutflow().add(event.amountOut()));
        summary.setTransactionCount(summary.getTransactionCount() + 1);
        dailyCurrencySummaryRepository.save(summary);
    }
}
