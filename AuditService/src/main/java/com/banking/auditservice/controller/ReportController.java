package com.banking.auditservice.controller;

import com.banking.auditservice.dto.ReportResponse;
import com.banking.auditservice.enums.Currency;
import com.banking.auditservice.service.serviceInterface.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Aggregated daily/weekly/monthly summaries")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    @Operation(summary = "Daily report", description = "Supports ?date=2025-01-15&currency=USD")
    public ResponseEntity<ReportResponse> getDailyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "Filter by currency (ISO 4217)", schema = @Schema(implementation = Currency.class))
            @RequestParam(required = false) Currency currency) {
        return ResponseEntity.ok(reportService.getDailyReport(date, currency));
    }

    @GetMapping("/weekly")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    public ResponseEntity<ReportResponse> getWeeklyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @Parameter(description = "Filter by currency (ISO 4217)", schema = @Schema(implementation = Currency.class))
            @RequestParam(required = false) Currency currency) {
        return ResponseEntity.ok(reportService.getWeeklyReport(weekStart, currency));
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyRole('AUDITOR','ADMIN')")
    public ResponseEntity<ReportResponse> getMonthlyReport(
            @RequestParam int year,
            @RequestParam int month,
            @Parameter(description = "Filter by currency (ISO 4217)", schema = @Schema(implementation = Currency.class))
            @RequestParam(required = false) Currency currency) {
        return ResponseEntity.ok(reportService.getMonthlyReport(year, month, currency));
    }
}
