package com.audionovelashero.api.auth.security;

public record RateLimitDecision(
        boolean allowed,
        long currentCount,
        long retryAfterSeconds
) {
}
