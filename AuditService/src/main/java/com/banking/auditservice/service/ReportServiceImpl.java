package com.banking.auditservice.service;

import com.banking.auditservice.dto.DailySummaryResponse;
import com.banking.auditservice.dto.ReportResponse;
import com.banking.auditservice.entity.DailyCurrencySummary;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.mapper.AuditMapper;
import com.banking.auditservice.repository.DailyCurrencySummaryRepository;
import com.banking.auditservice.service.serviceInterface.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final DailyCurrencySummaryRepository dailyCurrencySummaryRepository;
    private final AuditMapper auditMapper;


    @Override
    public ReportResponse getDailyReport(LocalDate date, Currency currency) {
        List<DailyCurrencySummary> summaries = dailyCurrencySummaryRepository
                .findDailySummaries(date, currency);

        return buildReport("daily", date, date, summaries);
    }

    @Override
    public ReportResponse getWeeklyReport(LocalDate weekStart, Currency currency) {
        LocalDate weekEnd = weekStart.plusDays(6);
        List<DailyCurrencySummary> summaries = currency != null
                ? dailyCurrencySummaryRepository
                        .findAllBySummaryDateBetweenAndCurrencyOrderBySummaryDateAsc(weekStart, weekEnd, currency)
                : dailyCurrencySummaryRepository
                        .findAllBySummaryDateBetweenOrderBySummaryDateAsc(weekStart, weekEnd);
        return buildReport("weekly", weekStart, weekEnd, summaries);
    }

    @Override
    public ReportResponse getMonthlyReport(int year, int month, Currency currency) {
        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
        List<DailyCurrencySummary> summaries = currency != null
                ? dailyCurrencySummaryRepository
                        .findAllBySummaryDateBetweenAndCurrencyOrderBySummaryDateAsc(from, to, currency)
                : dailyCurrencySummaryRepository
                        .findAllBySummaryDateBetweenOrderBySummaryDateAsc(from, to);
        return buildReport("monthly", from, to, summaries);
    }

    private ReportResponse buildReport(String period, LocalDate from, LocalDate to,
                                       List<DailyCurrencySummary> summaries) {
        List<DailySummaryResponse> responses = auditMapper.toDailySummaryResponseList(summaries);

        BigDecimal totalInflow = summaries.stream()
                .map(DailyCurrencySummary::getTotalInflow)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutflow = summaries.stream()
                .map(DailyCurrencySummary::getTotalOutflow)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalTransactionCount = summaries.stream()
                .mapToLong(DailyCurrencySummary::getTransactionCount)
                .sum();

        return new ReportResponse(period, from, to, responses, totalInflow, totalOutflow,
                totalTransactionCount);
    }
}
