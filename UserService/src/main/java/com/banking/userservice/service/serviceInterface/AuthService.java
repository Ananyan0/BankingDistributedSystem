package com.banking.userservice.service.serviceInterface;

import com.banking.userservice.dto.request.LoginRequest;
import com.banking.userservice.dto.request.RefreshTokenRequest;
import com.banking.userservice.dto.request.RegisterRequest;
import com.banking.userservice.dto.response.AuthResponse;

import java.util.UUID;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(UUID userId);
}
