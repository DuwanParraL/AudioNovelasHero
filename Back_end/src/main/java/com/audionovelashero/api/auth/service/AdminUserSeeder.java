package com.audionovelashero.api.auth.service;

import com.audionovelashero.api.auth.config.AdminSeederProperties;
import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.auth.admin-seed", name = "enabled", havingValue = "true")
public class AdminUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserSeeder.class);

    private final AdminSeederProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserSeeder(
            AdminSeederProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String trimmedUsername = properties.username() != null ? properties.username().trim() : "";
        if (trimmedUsername.isBlank()) {
            throw new IllegalStateException(
                    "app.auth.admin-seed.username must not be blank when admin seed is enabled."
            );
        }

        String normalizedUsername = trimmedUsername.toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            log.info("Admin seed skipped: user '{}' already exists.", normalizedUsername);
            return;
        }

        if (properties.password() == null || properties.password().isBlank()) {
            throw new IllegalStateException(
                    "app.auth.admin-seed.password must not be blank when admin seed is enabled."
            );
        }

        String normalizedEmail = (properties.email() == null || properties.email().isBlank())
                ? null
                : properties.email().trim().toLowerCase(Locale.ROOT);
        String displayName = (properties.displayName() == null || properties.displayName().isBlank())
                ? trimmedUsername
                : properties.displayName().trim();

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setEmail(normalizedEmail);
        admin.setDisplayName(displayName);
        admin.setPasswordHash(passwordEncoder.encode(properties.password()));
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);

        userRepository.save(admin);
        log.info("Initial ADMIN user '{}' seeded successfully.", normalizedUsername);
    }
}
