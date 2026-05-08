package com.banking.userservice.dto.request;

import com.banking.userservice.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(
        @NotNull
        @Schema(description = "Role to assign to the user", implementation = Role.class, enumAsRef = true)
        Role role
) {}
