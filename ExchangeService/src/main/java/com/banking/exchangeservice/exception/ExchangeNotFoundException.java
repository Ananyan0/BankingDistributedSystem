package com.banking.exchangeservice.exception;

public class ExchangeNotFoundException extends RuntimeException {

    public ExchangeNotFoundException(String message) {
        super(message);
    }
}
