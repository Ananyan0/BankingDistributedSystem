package com.banking.transactionservice.client;

import com.banking.transactionservice.config.FeignConfig;
import com.banking.transactionservice.dto.AccountResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "account-service",
        url = "${account.service.url}",
        configuration = FeignConfig.class,
        fallback = AccountServiceClientFallback.class
)
public interface AccountServiceClient {

    @GetMapping("/api/v1/internal/accounts/{accountNumber}")
    AccountResponse getAccount(@PathVariable String accountNumber);

    @PatchMapping("/api/v1/internal/accounts/{accountNumber}/balance")
    AccountResponse debitAccount(
            @PathVariable String accountNumber,
            @RequestBody BalanceUpdateRequest request);

    @PatchMapping("/api/v1/internal/accounts/{accountNumber}/balance")
    AccountResponse creditAccount(
            @PathVariable String accountNumber,
            @RequestBody BalanceUpdateRequest request);
}
