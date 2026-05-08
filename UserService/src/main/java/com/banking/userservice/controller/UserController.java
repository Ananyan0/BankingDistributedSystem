package com.banking.userservice.controller;

import com.banking.userservice.dto.request.UpdateProfileRequest;
import com.banking.userservice.dto.request.UpdateRoleRequest;
import com.banking.userservice.dto.response.UserResponse;
import com.banking.userservice.service.serviceInterface.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile management — requires gateway auth headers")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(
            summary = "Get current authenticated user's profile",
            security = @SecurityRequirement(name = "Bearer Auth")
    )
    public ResponseEntity<UserResponse> getMe(Authentication authentication) {
        return ResponseEntity.ok(userService.getCurrentUser(extractUserId(authentication)));
    }

    @PutMapping("/me")
    @Operation(
            summary = "Update current user's profile",
            security = @SecurityRequirement(name = "Bearer Auth")
    )
    public ResponseEntity<UserResponse> updateMe(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(userService.updateProfile(extractUserId(authentication), request));
    }

    @GetMapping
    @Operation(
            summary = "List all users — paginated",
            description = "Staff and admin only.",
            security = @SecurityRequirement(name = "Bearer Auth"),
            parameters = {
                    @Parameter(name = "page",
                            description = "Page number (0-based)",
                            schema = @Schema(type = "integer", defaultValue = "0", example = "0")),
                    @Parameter(name = "size",
                            description = "Page size",
                            schema = @Schema(type = "integer", defaultValue = "20", example = "20")),
                    @Parameter(name = "sort",
                            description = "Sort field and direction — e.g. createdAt,desc or email,asc",
                            schema = @Schema(type = "string", example = "createdAt,desc"))
            }
    )
    @PreAuthorize("hasAnyRole('EMPLOYEE','AUDITOR','ADMIN')")
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @Parameter(hidden = true)
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(userService.getAllUsers(pageable));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get user by ID — admin only",
            security = @SecurityRequirement(name = "Bearer Auth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserById(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Soft-delete a user — admin only",
            description = "Sets enabled=false. Does not remove the database row.",
            security = @SecurityRequirement(name = "Bearer Auth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> softDeleteUser(@PathVariable("id") UUID id) {
        userService.softDeleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/role")
    @Operation(
            summary = "Update a user's role — admin only",
            security = @SecurityRequirement(name = "Bearer Auth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> updateUserRole(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateRoleRequest request) {
        userService.updateUserRole(id, request.role());
        return ResponseEntity.noContent().build();
    }

    private UUID extractUserId(Authentication auth) {
        return (UUID) auth.getDetails();
    }
}
