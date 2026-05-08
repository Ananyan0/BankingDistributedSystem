package com.banking.auditservice.service;

import com.banking.auditservice.dto.AuditLogResponse;
import com.banking.auditservice.enums.EventType;
import com.banking.auditservice.exception.AuditLogNotFoundException;
import com.banking.auditservice.mapper.AuditMapper;
import com.banking.auditservice.repository.AuditLogRepository;
import com.banking.auditservice.service.serviceInterface.AuditService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final AuditMapper auditMapper;
    private final MeterRegistry meterRegistry;

    @PostConstruct
    public void initMetrics() {
        Gauge.builder("audit_log_total_entries", auditLogRepository, repo -> (double) repo.count())
                .description("Current total number of audit log entries")
                .register(meterRegistry);
    }

    @Override
    public Page<AuditLogResponse> getAllLogs(Pageable pageable) {
        return auditLogRepository.findAll(pageable)
                .map(auditMapper::toAuditLogResponse);
    }

    @Override
    public Page<AuditLogResponse> getLogsByEventType(EventType type, Pageable pageable) {
        return auditLogRepository.findAllByEventTypeOrderByCreatedAtDesc(type, pageable)
                .map(auditMapper::toAuditLogResponse);
    }

    @Override
    public Page<AuditLogResponse> getLogsByEmployeeId(UUID employeeId, Pageable pageable) {
        return auditLogRepository.findAllByEmployeeIdOrderByCreatedAtDesc(employeeId, pageable)
                .map(auditMapper::toAuditLogResponse);
    }

    @Override
    public Page<AuditLogResponse> getLogsByDateRange(OffsetDateTime from, OffsetDateTime to,
                                                     Pageable pageable) {
        return auditLogRepository.findAllByCreatedAtBetweenOrderByCreatedAtDesc(from, to, pageable)
                .map(auditMapper::toAuditLogResponse);
    }

    @Override
    public AuditLogResponse getLogById(UUID id) {
        return auditLogRepository.findById(id)
                .map(auditMapper::toAuditLogResponse)
                .orElseThrow(() -> new AuditLogNotFoundException("Audit log not found: " + id));
    }
}
