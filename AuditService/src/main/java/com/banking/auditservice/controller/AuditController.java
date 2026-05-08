package com.banking.auditservice.controller;

import com.banking.auditservice.dto.AuditLogResponse;
import com.banking.auditservice.enums.EventType;
import com.banking.auditservice.service.serviceInterface.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "Immutable audit log retrieval — read only")
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE','AUDITOR','ADMIN')")
    @Operation(
            summary = "All audit logs — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<AuditLogResponse>> getAllLogs(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(auditService.getAllLogs(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','AUDITOR','ADMIN')")
    public ResponseEntity<AuditLogResponse> getLogById(@PathVariable UUID id) {
        return ResponseEntity.ok(auditService.getLogById(id));
    }

    @GetMapping("/type/{type}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','AUDITOR','ADMIN')")
    @Operation(
            summary = "Audit logs by event type — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<AuditLogResponse>> getLogsByEventType(
            @Parameter(description = "Event type to filter by", schema = @Schema(implementation = EventType.class))
            @PathVariable EventType type,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(auditService.getLogsByEventType(type, pageable));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    @Operation(
            summary = "Audit logs by employee — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<AuditLogResponse>> getLogsByEmployeeId(
            @PathVariable UUID employeeId,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(auditService.getLogsByEmployeeId(employeeId, pageable));
    }

    @GetMapping("/range")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    @Operation(
            summary = "Audit logs by date range — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<AuditLogResponse>> getLogsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(auditService.getLogsByDateRange(from, to, pageable));
    }
}
