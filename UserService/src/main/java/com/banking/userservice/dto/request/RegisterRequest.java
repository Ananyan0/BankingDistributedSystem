package com.banking.userservice.dto.request;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "[a-zA-Z0-9_]+",
                 message = "Username may only contain letters, digits, and underscores")
        String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName
) {}
