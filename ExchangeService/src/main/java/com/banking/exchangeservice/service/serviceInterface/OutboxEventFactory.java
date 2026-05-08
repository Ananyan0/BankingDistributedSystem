package com.banking.exchangeservice.service.serviceInterface;

import com.banking.exchangeservice.entity.Exchange;
import com.banking.exchangeservice.entity.OutboxEvent;

public interface OutboxEventFactory {

    OutboxEvent buildExchangeCompletedEvent(Exchange exchange);

    OutboxEvent buildExchangeFailedEvent(Exchange exchange);
}
