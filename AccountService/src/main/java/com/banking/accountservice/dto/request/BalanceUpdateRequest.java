package com.banking.accountservice.dto.request;

import com.banking.accountservice.enums.BalanceOperation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BalanceUpdateRequest(
        @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount,
        @NotNull
        @Schema(description = "Direction of the balance change", implementation = BalanceOperation.class, enumAsRef = true)
        BalanceOperation operation,
        @NotBlank @Size(max = 100) String reference
) {
}
