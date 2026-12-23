package com.audionovelashero.api.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProxyProperties(boolean trustForwardedHeaders) {
}
