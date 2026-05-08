package com.banking.auditservice.service.serviceInterface;

import com.banking.auditservice.dto.ReportResponse;
import com.banking.auditservice.enums.Currency;

import java.time.LocalDate;

public interface ReportService {

    ReportResponse getDailyReport(LocalDate date, Currency currency);

    ReportResponse getWeeklyReport(LocalDate weekStart, Currency currency);

    ReportResponse getMonthlyReport(int year, int month, Currency currency);
}
