package com.banking.auditservice.entity;

import com.banking.auditservice.enums.AuditStatus;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.enums.EventType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EventType eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(nullable = false)
    private UUID referenceId;

    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Currency currencyIn;

    @Column(precision = 19, scale = 4)
    private BigDecimal amountIn;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Currency currencyOut;

    @Column(precision = 19, scale = 4)
    private BigDecimal amountOut;

    @Column(precision = 19, scale = 8)
    private BigDecimal appliedRate;

    @Column(name = "s3_receipt_url", length = 500)
    private String s3ReceiptUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditStatus status;

    @Column(length = 500)
    private String processingNote;

    @CreationTimestamp
    @Column(updatable = false)
    private OffsetDateTime createdAt;
}
