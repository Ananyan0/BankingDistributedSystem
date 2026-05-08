package com.banking.auditservice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportResponse(
        String period,
        LocalDate from,
        LocalDate to,
        List<DailySummaryResponse> summaries,
        BigDecimal grandTotalInflow,
        BigDecimal grandTotalOutflow,
        long totalTransactionCount
) {}
