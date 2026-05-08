package com.banking.auditservice.service.serviceInterface;


public interface S3StorageService {

    String uploadPdf(String key, byte[] content);
}
