package com.banking.transactionservice.client;

import com.banking.transactionservice.dto.AccountResponse;
import com.banking.transactionservice.exception.AccountServiceUnavailableException;
import org.springframework.stereotype.Component;

@Component
public class AccountServiceClientFallback implements AccountServiceClient {

    @Override
    public AccountResponse getAccount(String accountNumber) {
        throw new AccountServiceUnavailableException(
                "Account Service is temporarily unavailable — cannot retrieve account details");
    }

    @Override
    public AccountResponse debitAccount(String accountNumber, BalanceUpdateRequest request) {
        throw new AccountServiceUnavailableException(
                "Account Service is temporarily unavailable — transfer cannot proceed");
    }

    @Override
    public AccountResponse creditAccount(String accountNumber, BalanceUpdateRequest request) {
        throw new AccountServiceUnavailableException(
                "Account Service is temporarily unavailable — transfer cannot proceed");
    }
}
