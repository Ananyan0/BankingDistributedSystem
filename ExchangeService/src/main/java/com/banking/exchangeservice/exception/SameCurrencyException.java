package com.banking.exchangeservice.exception;

public class SameCurrencyException extends RuntimeException {

    public SameCurrencyException(String message) {
        super(message);
    }
}
