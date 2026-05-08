package com.banking.accountservice.controller;

import com.banking.accountservice.dto.request.BalanceUpdateRequest;
import com.banking.accountservice.dto.response.AccountResponse;
import com.banking.accountservice.service.serviceInterface.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/internal/accounts")
@RequiredArgsConstructor
@Tag(name = "Internal Accounts", description = "Internal service-to-service API — requires X-Internal-Secret header")
public class InternalAccountController {

    private final AccountService accountService;

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get account by account number — no ownership restriction")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.getAccount(accountNumber, null, "ADMIN"));
    }

    @PatchMapping("/{accountNumber}/balance")
    @Operation(summary = "Credit or debit an account balance")
    public ResponseEntity<AccountResponse> updateBalance(
            @PathVariable String accountNumber,
            @Valid @RequestBody BalanceUpdateRequest request) {
        return ResponseEntity.ok(accountService.updateBalance(accountNumber, request));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get all accounts for a given user ID")
    public ResponseEntity<List<AccountResponse>> getAccountsByUserId(@PathVariable UUID userId) {
        return ResponseEntity.ok(accountService.getAccountsByUserId(userId));
    }
}
