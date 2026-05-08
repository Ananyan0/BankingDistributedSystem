package com.banking.transactionservice.controller;

import com.banking.transactionservice.dto.TransactionResponse;
import com.banking.transactionservice.dto.TransferRequest;
import com.banking.transactionservice.service.serviceInterface.TransactionService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Money transfer — requires gateway auth headers")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    @Operation(summary = "Initiate a money transfer between two accounts")
    public ResponseEntity<TransactionResponse> initiateTransfer(
            @Valid @RequestBody TransferRequest request,
            Authentication authentication) {

        TransactionResponse response = transactionService.initiateTransfer(
                extractUserId(authentication), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    @Operation(
            summary = "My transaction history — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    public ResponseEntity<Page<TransactionResponse>> getMyTransactions(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            Authentication authentication) {

        return ResponseEntity.ok(
                transactionService.getMyTransactions(extractUserId(authentication), pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable UUID id,
            Authentication authentication) {

        return ResponseEntity.ok(transactionService.getTransaction(
                id,
                extractUserId(authentication),
                extractRole(authentication)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'AUDITOR', 'ADMIN')")
    @Operation(
            summary = "All transactions — paginated, staff only",
            description = "Supports ?page=0&size=20&sort=createdAt,desc&status=COMPLETED"
    )
    public ResponseEntity<Page<TransactionResponse>> getAllTransactions(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(transactionService.getAllTransactions(pageable));
    }

    private UUID extractUserId(Authentication authentication) {
        return (UUID) authentication.getDetails();
    }

    private String extractRole(Authentication authentication) {
        return authentication.getAuthorities().iterator().next()
                .getAuthority().replace("ROLE_", "");
    }
}
