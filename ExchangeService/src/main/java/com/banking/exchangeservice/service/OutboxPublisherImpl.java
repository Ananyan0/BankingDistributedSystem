package com.banking.exchangeservice.service;

import com.banking.exchangeservice.entity.OutboxEvent;
import com.banking.exchangeservice.repository.OutboxEventRepository;
import com.banking.exchangeservice.service.serviceInterface.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisherImpl implements OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${outbox.poller.fixed-delay-ms:5000}")
    @Transactional
    @Override
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository
                .findUnpublishedEvents(PageRequest.of(0, 100));

        if (events.isEmpty()) {
            return;
        }

        int success = 0;
        int fail = 0;

        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send(
                                event.getTopic(),
                                event.getAggregateId().toString(),
                                event.getPayload())
                        .get(10, TimeUnit.SECONDS);

                event.setPublished(true);
                event.setPublishedAt(OffsetDateTime.now());
                success++;
            } catch (Exception e) {
                event.setRetryCount(event.getRetryCount() + 1);
                fail++;
                log.error("Failed to publish outbox event {} (attempt {}): {}",
                        event.getId(), event.getRetryCount(), e.getMessage());
            }
        }

        outboxEventRepository.saveAll(events);
        log.info("Outbox poll: published={}, failed={}", success, fail);
    }
}
