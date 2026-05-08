package com.banking.transactionservice.service;

import com.banking.transactionservice.client.AccountServiceClient;
import com.banking.transactionservice.client.BalanceUpdateRequest;
import com.banking.transactionservice.dto.AccountResponse;
import com.banking.transactionservice.dto.TransactionResponse;
import com.banking.transactionservice.dto.TransferRequest;
import com.banking.transactionservice.entity.OutboxEvent;
import com.banking.transactionservice.entity.Transaction;
import com.banking.transactionservice.enums.TransactionStatus;
import com.banking.transactionservice.enums.TransactionType;
import com.banking.transactionservice.exception.AccountOwnershipException;
import com.banking.transactionservice.exception.AccountServiceUnavailableException;
import com.banking.transactionservice.exception.InsufficientFundsException;
import com.banking.transactionservice.exception.InvalidStateException;
import com.banking.transactionservice.exception.SameAccountTransferException;
import com.banking.transactionservice.exception.TransactionNotFoundException;
import com.banking.transactionservice.mapper.TransactionMapper;
import com.banking.transactionservice.repository.OutboxEventRepository;
import com.banking.transactionservice.repository.TransactionRepository;
import com.banking.transactionservice.service.serviceInterface.TransactionService;
import feign.FeignException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AccountServiceClient accountServiceClient;
    private final OutboxEventFactory outboxEventFactory;
    private final TransactionMapper transactionMapper;
    private final MeterRegistry meterRegistry;

    private Counter transfersInitiatedCounter;
    private Counter transfersCompletedCounter;
    private Counter failedInsufficientFundsCounter;
    private Counter failedAccountErrorCounter;
    private Counter failedCompensationCounter;

    @PostConstruct
    void initMetrics() {
        transfersInitiatedCounter  = meterRegistry.counter("transfers_initiated_total");
        transfersCompletedCounter  = meterRegistry.counter("transfers_completed_total");
        failedInsufficientFundsCounter = meterRegistry.counter("transfers_failed_total",
                "reason", "insufficient_funds");
        failedAccountErrorCounter  = meterRegistry.counter("transfers_failed_total",
                "reason", "account_error");
        failedCompensationCounter  = meterRegistry.counter("transfers_failed_total",
                "reason", "compensation_failed");
    }

    @Override
    @Transactional(noRollbackFor = {InsufficientFundsException.class, AccountServiceUnavailableException.class})
    public TransactionResponse initiateTransfer(UUID userId, TransferRequest request) {

        if (request.sourceAccountNumber().equals(request.destinationAccountNumber())) {
            throw new SameAccountTransferException("Source and destination accounts must differ");
        }

        AccountResponse sourceAccount = accountServiceClient.getAccount(request.sourceAccountNumber());
        if (!sourceAccount.userId().equals(userId)) {
            throw new AccountOwnershipException("Source account does not belong to requesting user");
        }
        if (!"ACTIVE".equals(sourceAccount.status())) {
            throw new InvalidStateException("Source account is not active");
        }

        AccountResponse destAccount = accountServiceClient.getAccount(request.destinationAccountNumber());
        if (!"ACTIVE".equals(destAccount.status())) {
            throw new InvalidStateException("Destination account is not active or does not exist");
        }

        Transaction tx = Transaction.builder()
                .sourceAccountNumber(request.sourceAccountNumber())
                .destinationAccountNumber(request.destinationAccountNumber())
                .initiatedByUserId(userId)
                .amount(request.amount())
                .currency(request.currency())
                .status(TransactionStatus.PENDING)
                .type(TransactionType.TRANSFER)
                .description(request.description())
                .build();

        tx = transactionRepository.save(tx);
        String txIdStr = tx.getId().toString();
        transfersInitiatedCounter.increment();

        try {
            accountServiceClient.debitAccount(
                    request.sourceAccountNumber(),
                    new BalanceUpdateRequest(request.amount(), "DEBIT", txIdStr));
        }
        catch (FeignException e) {
            tx.setStatus(TransactionStatus.FAILED);

            if (e.status() >= 400 && e.status() < 500) {
                tx.setFailureReason("Insufficient funds or invalid account rules");
                transactionRepository.save(tx);
                outboxEventRepository.save(outboxEventFactory.buildTransferFailedEvent(tx));
                failedInsufficientFundsCounter.increment();
                throw new InsufficientFundsException("Not enough money on the account");
            } else {
                tx.setFailureReason("Account Service Error: " + e.getMessage());
                transactionRepository.save(tx);
                outboxEventRepository.save(outboxEventFactory.buildTransferFailedEvent(tx));
                failedAccountErrorCounter.increment();
                throw new AccountServiceUnavailableException("Account service failed during debit");
            }
        }
        catch (InsufficientFundsException e) {
            tx.setStatus(TransactionStatus.FAILED);
            tx.setFailureReason("Insufficient funds: " + e.getMessage());
            transactionRepository.save(tx);
            outboxEventRepository.save(outboxEventFactory.buildTransferFailedEvent(tx));
            failedInsufficientFundsCounter.increment();
            throw e;
        }
        catch (Exception e) {
            tx.setStatus(TransactionStatus.FAILED);
            tx.setFailureReason("Debit failed: " + e.getMessage());
            transactionRepository.save(tx);
            outboxEventRepository.save(outboxEventFactory.buildTransferFailedEvent(tx));
            failedAccountErrorCounter.increment();
            throw new AccountServiceUnavailableException("Debit failed: " + e.getMessage());
        }

        try {
            accountServiceClient.creditAccount(
                    request.destinationAccountNumber(),
                    new BalanceUpdateRequest(request.amount(), "CREDIT", txIdStr));
        } catch (Exception creditException) {
            log.error("Credit failed for tx {}. Attempting compensation debit reversal.", txIdStr);
            try {
                accountServiceClient.creditAccount(
                        request.sourceAccountNumber(),
                        new BalanceUpdateRequest(request.amount(), "CREDIT",
                                txIdStr + "-COMPENSATION"));
                tx.setStatus(TransactionStatus.FAILED);
                tx.setFailureReason("Credit to destination failed (source balance restored): "
                        + creditException.getMessage());
                failedAccountErrorCounter.increment();
            } catch (Exception compensationException) {
                log.error("CRITICAL: Compensation failed for tx {}. Manual intervention required. "
                                + "Source {} was debited but neither destination {} nor source were credited. Error: {}",
                        txIdStr,
                        request.sourceAccountNumber(),
                        request.destinationAccountNumber(),
                        compensationException.getMessage());
                tx.setStatus(TransactionStatus.COMPENSATION_FAILED);
                tx.setFailureReason("COMPENSATION_FAILED: " + compensationException.getMessage());
                failedCompensationCounter.increment();
            }
            transactionRepository.save(tx);
            outboxEventRepository.save(outboxEventFactory.buildTransferFailedEvent(tx));
            throw new AccountServiceUnavailableException(
                    "Transfer failed: " + creditException.getMessage());
        }

        tx.setStatus(TransactionStatus.COMPLETED);
        transactionRepository.save(tx);
        OutboxEvent completedEvent = outboxEventFactory.buildTransferCompletedEvent(tx);
        outboxEventRepository.save(completedEvent);
        transfersCompletedCounter.increment();

        log.info("Transfer {} completed: {} {} from {} to {}",
                txIdStr,
                request.amount(),
                request.currency(),
                request.sourceAccountNumber(),
                request.destinationAccountNumber());

        return transactionMapper.toTransactionResponse(tx);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(UUID transactionId, UUID userId, String role) {
        Transaction tx = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));

        if ("CUSTOMER".equals(role) && !tx.getInitiatedByUserId().equals(userId)) {
            throw new AccountOwnershipException("Transaction does not belong to requesting user");
        }

        return transactionMapper.toTransactionResponse(tx);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getMyTransactions(UUID userId, Pageable pageable) {
        return transactionRepository
                .findAllByInitiatedByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(transactionMapper::toTransactionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAll(pageable)
                .map(transactionMapper::toTransactionResponse);
    }
}
