package com.audionovelashero.api.media.dto;

import java.time.Instant;

public record PresignedUrlResult(String url, Instant expiresAt) {
}
