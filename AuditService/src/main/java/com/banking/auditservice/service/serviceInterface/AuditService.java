package com.banking.auditservice.service.serviceInterface;

import com.banking.auditservice.dto.AuditLogResponse;
import com.banking.auditservice.enums.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface AuditService {

    Page<AuditLogResponse> getAllLogs(Pageable pageable);

    Page<AuditLogResponse> getLogsByEventType(EventType type, Pageable pageable);

    Page<AuditLogResponse> getLogsByEmployeeId(UUID employeeId, Pageable pageable);

    Page<AuditLogResponse> getLogsByDateRange(OffsetDateTime from, OffsetDateTime to, Pageable pageable);

    AuditLogResponse getLogById(UUID id);
}
