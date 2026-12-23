package com.audionovelashero.api.auth.security;

import com.audionovelashero.api.auth.domain.UserRole;
import java.time.Instant;
import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        String username,
        UserRole role,
        String jti,
        Instant expiresAt
) {
}
