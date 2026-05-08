package com.banking.userservice.security.securityInterface;

import com.banking.userservice.entity.RefreshToken;
import com.banking.userservice.entity.User;

import java.util.UUID;

public interface TokenStoreService {

    RefreshToken createRefreshToken(User user);

    RefreshToken verifyAndGet(String token);

    void revokeAllForUser(UUID userId);
}
