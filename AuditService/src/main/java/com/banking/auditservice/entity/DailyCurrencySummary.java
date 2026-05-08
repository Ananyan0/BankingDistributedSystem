package com.banking.auditservice.entity;

import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.enums.EventType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "daily_currency_summaries",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"summary_date", "currency", "event_type"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyCurrencySummary {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private LocalDate summaryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Currency currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private EventType eventType;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalInflow;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalOutflow;

    @Column(nullable = false)
    private long transactionCount;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;
}
