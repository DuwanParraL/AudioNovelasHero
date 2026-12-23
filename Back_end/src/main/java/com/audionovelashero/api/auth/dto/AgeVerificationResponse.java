package com.audionovelashero.api.auth.dto;

import java.time.Instant;

public record AgeVerificationResponse(
        boolean ageVerified,
        Instant ageVerifiedAt
) {
}
