package com.banking.userservice.config;

import com.banking.userservice.entity.User;
import com.banking.userservice.enums.Role;
import com.banking.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${INITIAL_ADMIN_PASSWORD:admin1234}")
    private String initialAdminPassword;

    @Override
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        User admin = User.builder()
                .email("admin@banking.com")
                .username("admin")
                .password(passwordEncoder.encode(initialAdminPassword))
                .role(Role.ADMIN)
                .enabled(true)
                .build();

        userRepository.save(admin);

        log.warn("*** INITIAL ADMIN CREATED: admin@banking.com — " +
                 "change the password immediately via INITIAL_ADMIN_PASSWORD env var ***");
    }
}
