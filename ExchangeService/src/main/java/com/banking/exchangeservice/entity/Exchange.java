package com.banking.exchangeservice.entity;

import com.banking.exchangeservice.enums.Currency;
import com.banking.exchangeservice.enums.ExchangeStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "exchanges")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exchange {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Currency currencyIn;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amountIn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Currency currencyOut;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amountOut;

    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal appliedRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ExchangeStatus status = ExchangeStatus.PENDING;

    @Column(length = 500)
    private String failureReason;

    @CreationTimestamp
    @Column(updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;
}
