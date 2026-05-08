package com.banking.userservice.dto.response;

import com.banking.userservice.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String username,
        String firstName,
        String lastName,
        @Schema(description = "User role", implementation = Role.class, enumAsRef = true)
        Role role,
        boolean enabled,
        OffsetDateTime createdAt
) {}
