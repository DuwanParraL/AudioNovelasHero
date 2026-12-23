package com.audionovelashero.api.chapters.dto;

import java.time.Instant;
import java.util.UUID;

public record ChapterStreamResponse(
        UUID chapterId,
        UUID workId,
        String streamUrl,
        Instant expiresAt,
        int durationSec,
        String mimeType,
        Long sizeBytes
) {
}
