package com.audionovelashero.api.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.admin-seed")
public record AdminSeederProperties(
        boolean enabled,
        String username,
        String password,
        String displayName,
        String email
) {
}
