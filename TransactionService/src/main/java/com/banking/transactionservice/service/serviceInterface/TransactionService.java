package com.banking.transactionservice.service.serviceInterface;

import com.banking.transactionservice.dto.TransactionResponse;
import com.banking.transactionservice.dto.TransferRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TransactionService {

    TransactionResponse initiateTransfer(UUID userId, TransferRequest request);

    TransactionResponse getTransaction(UUID transactionId, UUID userId, String role);

    Page<TransactionResponse> getMyTransactions(UUID userId, Pageable pageable);

    Page<TransactionResponse> getAllTransactions(Pageable pageable);
}
