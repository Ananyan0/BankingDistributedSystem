package com.banking.userservice.security.securityInterface;

import com.banking.userservice.entity.User;

import java.util.UUID;

public interface JwtService {

    String generateAccessToken(User user);

    UUID extractUserId(String token);

    String extractRole(String token);

    String extractEmail(String token);
}
