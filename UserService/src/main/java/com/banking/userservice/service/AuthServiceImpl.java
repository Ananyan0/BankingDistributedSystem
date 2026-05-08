package com.banking.userservice.service;

import com.banking.userservice.config.JwtConfig;
import com.banking.userservice.dto.request.LoginRequest;
import com.banking.userservice.dto.request.RefreshTokenRequest;
import com.banking.userservice.dto.request.RegisterRequest;
import com.banking.userservice.dto.response.AuthResponse;
import com.banking.userservice.entity.RefreshToken;
import com.banking.userservice.entity.User;
import com.banking.userservice.enums.Role;
import com.banking.userservice.exception.UserAlreadyExistsException;
import com.banking.userservice.mapper.UserMapper;
import com.banking.userservice.repository.UserRepository;
import com.banking.userservice.security.securityInterface.JwtService;
import com.banking.userservice.security.securityInterface.TokenStoreService;
import com.banking.userservice.service.serviceInterface.AuthService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final TokenStoreService tokenStoreService;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final MeterRegistry meterRegistry;
    private final JwtConfig jwtConfig;

    private Counter usersRegisteredTotal;

    @PostConstruct
    public void init() {
        usersRegisteredTotal = Counter.builder("users_registered_total")
                .description("Total successful user registrations")
                .register(meterRegistry);
    }

    @Override
    public AuthResponse register(RegisterRequest request) {
        String email    = request.email().toLowerCase().trim();
        String username = request.username().toLowerCase().trim();

        if (userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException("Email already in use");
        }
        if (userRepository.existsByUsername(username)) {
            throw new UserAlreadyExistsException("Username already in use");
        }

        User user = User.builder()
                .email(email)
                .username(username)
                .password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(Role.CUSTOMER)
                .enabled(true)
                .build();

        user = userRepository.save(user);
        usersRegisteredTotal.increment();

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = tokenStoreService.createRefreshToken(user);

        log.info("User '{}' registered successfully", username);

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer",
                jwtConfig.getExpirationMs() / 1000,
                userMapper.toUserResponse(user));
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String email = request.email().toLowerCase().trim();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!user.isEnabled()) {
            throw new DisabledException("Account is disabled");
        }

        tokenStoreService.revokeAllForUser(user.getId());

        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = tokenStoreService.createRefreshToken(user);

        log.info("User '{}' authenticated successfully", user.getUsername());

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer",
                jwtConfig.getExpirationMs() / 1000,
                userMapper.toUserResponse(user));
    }

    @Override
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken refreshToken = tokenStoreService.verifyAndGet(request.refreshToken());
        User user = refreshToken.getUser();

        String newAccessToken = jwtService.generateAccessToken(user);

        return new AuthResponse(
                newAccessToken,
                refreshToken.getToken(),
                "Bearer",
                jwtConfig.getExpirationMs() / 1000,
                userMapper.toUserResponse(user));
    }

    @Override
    public void logout(UUID userId) {
        tokenStoreService.revokeAllForUser(userId);
        log.info("User '{}' logged out", userId);
    }
}
