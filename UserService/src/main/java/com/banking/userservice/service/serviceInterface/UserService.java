package com.banking.userservice.service.serviceInterface;

import com.banking.userservice.dto.request.UpdateProfileRequest;
import com.banking.userservice.dto.response.UserResponse;
import com.banking.userservice.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {

    UserResponse getCurrentUser(UUID userId);

    UserResponse updateProfile(UUID userId, UpdateProfileRequest request);

    Page<UserResponse> getAllUsers(Pageable pageable);

    UserResponse getUserById(UUID id);

    void softDeleteUser(UUID id);

    void updateUserRole(UUID userId, Role newRole);
}
