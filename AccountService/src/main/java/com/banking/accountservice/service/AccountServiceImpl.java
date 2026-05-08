package com.banking.accountservice.service;

import com.banking.accountservice.dto.request.BalanceUpdateRequest;
import com.banking.accountservice.dto.request.CreateAccountRequest;
import com.banking.accountservice.dto.request.UpdateAccountStatusRequest;
import com.banking.accountservice.dto.response.AccountResponse;
import com.banking.accountservice.dto.response.AccountSummaryResponse;
import com.banking.accountservice.entity.Account;
import com.banking.accountservice.enums.AccountStatus;
import com.banking.accountservice.enums.BalanceOperation;
import com.banking.accountservice.exception.AccountAlreadyClosedException;
import com.banking.accountservice.exception.AccountLimitExceededException;
import com.banking.accountservice.exception.AccountNotFoundException;
import com.banking.accountservice.exception.InsufficientFundsException;
import com.banking.accountservice.exception.InvalidAccountOperationException;
import com.banking.accountservice.mapper.AccountMapper;
import com.banking.accountservice.repository.AccountRepository;
import com.banking.accountservice.service.serviceInterface.AccountNumberGenerator;
import com.banking.accountservice.service.serviceInterface.AccountService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final AccountNumberGenerator accountNumberGenerator;
    private final MeterRegistry meterRegistry;

    @Value("${account.max-per-type:3}")
    private int maxPerType;

    private Counter accountsClosedCounter;

    @PostConstruct
    public void initMetrics() {
        accountsClosedCounter = meterRegistry.counter("accounts_closed_total");
    }

    @Override
    public AccountResponse createAccount(UUID userId, CreateAccountRequest request) {
        long existing = accountRepository.countByUserIdAndAccountTypeAndStatusNot(
                userId, request.accountType(), AccountStatus.CLOSED);
        if (existing >= maxPerType) {
            throw new AccountLimitExceededException(
                    "Max " + maxPerType + " " + request.accountType() + " accounts allowed per user");
        }

        String accountNumber = accountNumberGenerator.generate(request.currency().name());

        Account account = Account.builder()
                .userId(userId)
                .accountNumber(accountNumber)
                .accountType(request.accountType())
                .currency(request.currency())
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .build();

        Account saved = accountRepository.save(account);

        meterRegistry.counter("accounts_created_total",
                "type", request.accountType().name(),
                "currency", request.currency().name()).increment();

        log.info("Account {} created for user {} [type={}, currency={}]",
                saved.getAccountNumber(), userId, request.accountType(), request.currency());

        return accountMapper.toAccountResponse(saved);
    }

    @Override
    public List<AccountResponse> getMyAccounts(UUID userId) {
        return accountMapper.toAccountResponseList(
                accountRepository.findAllByUserIdOrderByCreatedAtDesc(userId));
    }

    @Override
    public AccountResponse getAccount(String accountNumber, UUID requestingUserId, String requestingRole) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account not found: " + accountNumber));

        if ("CUSTOMER".equals(requestingRole) && !account.getUserId().equals(requestingUserId)) {
            throw new AccessDeniedException("Account does not belong to requesting user");
        }

        return accountMapper.toAccountResponse(account);
    }

    @Override
    public Page<AccountSummaryResponse> getAllAccounts(Pageable pageable) {
        return accountRepository.findAll(pageable).map(accountMapper::toAccountSummaryResponse);
    }

    @Override
    public AccountResponse updateStatus(String accountNumber, UpdateAccountStatusRequest request) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account not found: " + accountNumber));

        if (account.isClosed()) {
            throw new InvalidAccountOperationException("Cannot modify a closed account");
        }
        if (request.status() == AccountStatus.CLOSED) {
            throw new InvalidAccountOperationException("Use the DELETE endpoint to close accounts");
        }

        account.setStatus(request.status());
        Account saved = accountRepository.save(account);
        log.info("Account {} status updated to {}", accountNumber, request.status());
        return accountMapper.toAccountResponse(saved);
    }

    @Override
    public void closeAccount(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account not found: " + accountNumber));

        if (account.isClosed()) {
            throw new AccountAlreadyClosedException("Account is already closed");
        }
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new InvalidAccountOperationException(
                    "Cannot close account with non-zero balance. Current balance: "
                    + account.getBalance());
        }

        account.setStatus(AccountStatus.CLOSED);
        accountRepository.save(account);

        accountsClosedCounter.increment();
        log.info("Account {} closed", accountNumber);
    }

    @Override
    @Transactional
    public AccountResponse updateBalance(String accountNumber, BalanceUpdateRequest request) {
        Account account = accountRepository.findByAccountNumberWithLock(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Account not found: " + accountNumber));

        if (account.isClosed()) {
            throw new InvalidAccountOperationException("Cannot update balance of a closed account");
        }
        if (account.getStatus() == AccountStatus.SUSPENDED) {
            throw new InvalidAccountOperationException("Cannot update balance of a suspended account");
        }

        BigDecimal newBalance;
        if (request.operation() == BalanceOperation.DEBIT) {
            newBalance = account.getBalance().subtract(request.amount());
            if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new InsufficientFundsException(
                        "Insufficient funds. Available: " + account.getBalance()
                        + ", requested: " + request.amount());
            }
        } else {
            newBalance = account.getBalance().add(request.amount());
        }

        account.setBalance(newBalance.setScale(4, RoundingMode.HALF_UP));
        Account saved = accountRepository.save(account);

        meterRegistry.counter("balance_updates_total",
                "operation", request.operation().name()).increment();

        log.info("Balance {} on account {} [ref={}]",
                request.operation(), accountNumber, request.reference());

        return accountMapper.toAccountResponse(saved);
    }

    @Override
    public List<AccountResponse> getAccountsByUserId(UUID userId) {
        return accountMapper.toAccountResponseList(
                accountRepository.findAllByUserIdOrderByCreatedAtDesc(userId));
    }
}
