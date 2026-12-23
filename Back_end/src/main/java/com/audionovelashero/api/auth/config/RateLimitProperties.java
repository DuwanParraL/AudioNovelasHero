package com.audionovelashero.api.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit.auth")
public record RateLimitProperties(
        boolean enabled,
        int maxRequests,
        long windowSeconds
) {
    public RateLimitProperties {
        if (maxRequests < 1) {
            maxRequests = 10;
        }
        if (windowSeconds < 1) {
            windowSeconds = 60L;
        }
    }
}
