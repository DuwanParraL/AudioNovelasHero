package com.audionovelashero.api.auth.dto;

import java.time.Instant;

public record AuthSessionResponse(
        UserProfileResponse user,
        String token,
        Instant expiresAt
) {
}
