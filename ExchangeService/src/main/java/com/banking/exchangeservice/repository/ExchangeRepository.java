package com.banking.exchangeservice.repository;

import com.banking.exchangeservice.entity.Exchange;
import com.banking.exchangeservice.enums.ExchangeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExchangeRepository extends JpaRepository<Exchange, UUID> {

    Page<Exchange> findAllByEmployeeIdOrderByCreatedAtDesc(UUID employeeId, Pageable pageable);

    Page<Exchange> findAllByStatus(ExchangeStatus status, Pageable pageable);
}
