package com.banking.auditservice.repository;

import com.banking.auditservice.entity.AuditLog;
import com.banking.auditservice.enums.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    Page<AuditLog> findAllByEventTypeOrderByCreatedAtDesc(EventType type, Pageable pageable);

    Page<AuditLog> findAllByEmployeeIdOrderByCreatedAtDesc(UUID employeeId, Pageable pageable);

    Page<AuditLog> findAllByCreatedAtBetweenOrderByCreatedAtDesc(
            OffsetDateTime from, OffsetDateTime to, Pageable pageable);
}
