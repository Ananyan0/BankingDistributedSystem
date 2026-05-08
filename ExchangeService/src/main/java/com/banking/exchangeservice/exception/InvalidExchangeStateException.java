package com.banking.exchangeservice.exception;

public class InvalidExchangeStateException extends RuntimeException {

    public InvalidExchangeStateException(String message) {
        super(message);
    }
}
