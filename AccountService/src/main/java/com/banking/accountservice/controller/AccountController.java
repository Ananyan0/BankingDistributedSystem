package com.banking.accountservice.controller;

import com.banking.accountservice.dto.request.CreateAccountRequest;
import com.banking.accountservice.dto.request.UpdateAccountStatusRequest;
import com.banking.accountservice.dto.response.AccountResponse;
import com.banking.accountservice.dto.response.AccountSummaryResponse;
import com.banking.accountservice.service.serviceInterface.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Account management — requires gateway identity headers")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @Operation(summary = "Create a new account for the authenticated user")
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request,
            Authentication auth) {
        UUID userId = extractUserId(auth);
        AccountResponse response = accountService.createAccount(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    @Operation(summary = "Get all accounts belonging to the authenticated user")
    public ResponseEntity<List<AccountResponse>> getMyAccounts(Authentication auth) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.ok(accountService.getMyAccounts(userId));
    }

    @GetMapping("/{accountNumber}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get account by account number — CUSTOMER role is restricted to own accounts")
    public ResponseEntity<AccountResponse> getAccount(
            @PathVariable String accountNumber,
            Authentication auth) {
        UUID userId = extractUserId(auth);
        String role = extractRole(auth);
        return ResponseEntity.ok(accountService.getAccount(accountNumber, userId, role));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE','AUDITOR','ADMIN')")
    @Operation(
            summary = "Paginated list of all accounts — EMPLOYEE, AUDITOR, ADMIN only",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<AccountSummaryResponse>> getAllAccounts(
            @ParameterObject
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(accountService.getAllAccounts(pageable));
    }

    @PatchMapping("/{accountNumber}/status")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    @Operation(summary = "Update account status — EMPLOYEE, ADMIN only; CLOSED status rejected here")
    public ResponseEntity<AccountResponse> updateStatus(
            @PathVariable String accountNumber,
            @Valid @RequestBody UpdateAccountStatusRequest request) {
        return ResponseEntity.ok(accountService.updateStatus(accountNumber, request));
    }

    @DeleteMapping("/{accountNumber}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Close an account permanently — ADMIN only; balance must be zero")
    public ResponseEntity<Void> closeAccount(@PathVariable String accountNumber) {
        accountService.closeAccount(accountNumber);
        return ResponseEntity.noContent().build();
    }

    private UUID extractUserId(Authentication auth) {
        return (UUID) auth.getDetails();
    }

    private String extractRole(Authentication auth) {
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }
}
