package com.banking.auditservice.repository;

import com.banking.auditservice.entity.DailyCurrencySummary;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyCurrencySummaryRepository extends JpaRepository<DailyCurrencySummary, UUID> {

    Optional<DailyCurrencySummary> findBySummaryDateAndCurrencyAndEventType(
            LocalDate date, Currency currency, EventType eventType);

    List<DailyCurrencySummary> findAllBySummaryDateBetweenOrderBySummaryDateAsc(
            LocalDate from, LocalDate to);

    List<DailyCurrencySummary> findAllBySummaryDateBetweenAndCurrencyOrderBySummaryDateAsc(
            LocalDate from, LocalDate to, Currency currency);

    List<DailyCurrencySummary> findAllBySummaryDateBetweenAndEventTypeOrderBySummaryDateAsc(
            LocalDate from, LocalDate to, EventType eventType);

    @Query("""
    SELECT d FROM DailyCurrencySummary d 
    WHERE d.summaryDate = :date 
    AND (:currency IS NULL OR d.currency = :currency)
    ORDER BY d.summaryDate ASC
    """)
    List<DailyCurrencySummary> findDailySummaries(
            @Param("date") LocalDate date,
            @Param("currency") Currency currency
    );
}
