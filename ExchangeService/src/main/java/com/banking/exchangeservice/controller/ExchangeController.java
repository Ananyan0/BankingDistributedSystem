package com.banking.exchangeservice.controller;

import com.banking.exchangeservice.dto.ExchangeRequest;
import com.banking.exchangeservice.dto.ExchangeResponse;
import com.banking.exchangeservice.dto.QuoteResponse;
import com.banking.exchangeservice.enums.Currency;
import com.banking.exchangeservice.service.serviceInterface.ExchangeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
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

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exchanges")
@RequiredArgsConstructor
@Tag(name = "Exchanges", description = "Cash desk currency exchange operations")
public class ExchangeController {

    private final ExchangeService exchangeService;

    @GetMapping("/quote")
    @Operation(summary = "Preview exchange rate before recording")
    public ResponseEntity<QuoteResponse> getQuote(
            @Parameter(description = "Source currency", schema = @Schema(implementation = Currency.class))
            @RequestParam Currency from,
            @Parameter(description = "Target currency", schema = @Schema(implementation = Currency.class))
            @RequestParam Currency to,
            @RequestParam @DecimalMin("0.01") BigDecimal amount) {

        return ResponseEntity.ok(exchangeService.getQuote(from.name(), to.name(), amount));
    }

    @PostMapping
    @Operation(summary = "Record a cash desk exchange")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<ExchangeResponse> recordExchange(
            @Valid @RequestBody ExchangeRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(exchangeService.recordExchange(extractEmployeeId(auth), request));
    }

    @GetMapping("/my")
    @Operation(
            summary = "My exchange history — paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Page<ExchangeResponse>> getMyExchanges(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            Authentication auth) {

        return ResponseEntity.ok(exchangeService.getMyExchanges(extractEmployeeId(auth), pageable));
    }

    @GetMapping
    @Operation(
            summary = "All exchanges — admin only, paginated",
            description = "Supports ?page=0&size=20&sort=createdAt,desc"
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ExchangeResponse>> getAllExchanges(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(exchangeService.getAllExchanges(pageable));
    }

    private UUID extractEmployeeId(Authentication auth) {
        return (UUID) auth.getDetails();
    }

    private String extractRole(Authentication auth) {
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get specific exchange record by ID")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<ExchangeResponse> getExchange(
            @PathVariable UUID id,
            Authentication auth) {
        return ResponseEntity.ok(exchangeService.getExchange(id, extractEmployeeId(auth), extractRole(auth)));
    }
}
