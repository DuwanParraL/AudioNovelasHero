package com.audionovelashero.api.auth.dto;

import com.audionovelashero.api.auth.domain.User;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String username,
        String email,
        String displayName,
        String role,
        boolean ageVerified,
        Instant ageVerifiedAt,
        Instant createdAt
) {

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole().name().toLowerCase(Locale.ROOT),
                user.getAgeVerifiedAt() != null,
                user.getAgeVerifiedAt(),
                user.getCreatedAt()
        );
    }
}
