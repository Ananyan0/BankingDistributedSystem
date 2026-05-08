package com.banking.auditservice.mapper;

import com.banking.auditservice.dto.AuditLogResponse;
import com.banking.auditservice.dto.DailySummaryResponse;
import com.banking.auditservice.entity.AuditLog;
import com.banking.auditservice.entity.DailyCurrencySummary;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface AuditMapper {

    AuditLogResponse toAuditLogResponse(AuditLog auditLog);

    List<AuditLogResponse> toAuditLogResponseList(List<AuditLog> logs);

    DailySummaryResponse toDailySummaryResponse(DailyCurrencySummary summary);

    List<DailySummaryResponse> toDailySummaryResponseList(List<DailyCurrencySummary> summaries);
}
