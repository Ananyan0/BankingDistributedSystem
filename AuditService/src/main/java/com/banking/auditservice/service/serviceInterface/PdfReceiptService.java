package com.banking.auditservice.service.serviceInterface;

import com.banking.auditservice.entity.AuditLog;
import com.banking.auditservice.exception.PdfGenerationException;

public interface PdfReceiptService {

    byte[] generateExchangeReceipt(AuditLog auditLog);
}
