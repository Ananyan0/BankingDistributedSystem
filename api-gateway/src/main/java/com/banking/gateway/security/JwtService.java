package com.banking.gateway.security;


public interface JwtService {

    boolean validateToken(String token);

    String extractUserId(String token);

    String extractRole(String token);

    String extractUsername(String token);
}
