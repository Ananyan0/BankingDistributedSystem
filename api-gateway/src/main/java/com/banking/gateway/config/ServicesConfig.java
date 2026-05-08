package com.banking.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "services")
public class ServicesConfig {

    private Service userService        = new Service();
    private Service accountService     = new Service();
    private Service transactionService = new Service();
    private Service exchangeService    = new Service();
    private Service auditService       = new Service();

    public static class Service {
        private String url;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }

    public Service getUserService() {
        return userService;
    }

    public void setUserService(Service userService) {
        this.userService = userService;
    }

    public Service getAccountService() {
        return accountService;
    }

    public void setAccountService(Service accountService) {
        this.accountService = accountService;
    }

    public Service getTransactionService() {
        return transactionService;
    }

    public void setTransactionService(Service transactionService) {
        this.transactionService = transactionService;
    }

    public Service getExchangeService() {
        return exchangeService;
    }

    public void setExchangeService(Service exchangeService) {
        this.exchangeService = exchangeService;
    }

    public Service getAuditService() {
        return auditService;
    }

    public void setAuditService(Service auditService) {
        this.auditService = auditService;
    }
}
