package com.banking.exchangeservice.service.serviceInterface;

public interface OutboxPublisher {

    void publishPendingEvents();
}
