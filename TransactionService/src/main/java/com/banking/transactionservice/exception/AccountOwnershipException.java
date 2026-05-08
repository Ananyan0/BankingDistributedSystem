package com.banking.transactionservice.exception;

public class AccountOwnershipException extends RuntimeException {

    public AccountOwnershipException(String message) {
        super(message);
    }
}
