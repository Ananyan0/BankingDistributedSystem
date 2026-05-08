package com.banking.transactionservice.repository;

import com.banking.transactionservice.entity.Transaction;
import com.banking.transactionservice.enums.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Page<Transaction> findAllByInitiatedByUserIdOrderByCreatedAtDesc(UUID initiatedByUserId, Pageable pageable);

    Optional<Transaction> findByIdAndInitiatedByUserId(UUID id, UUID userId);

    Page<Transaction> findAllByStatus(TransactionStatus status, Pageable pageable);
}
