package com.audionovelashero.api.chapters.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateChapterRequest(
        @Positive int order,
        @NotBlank @Size(max = 255) String title,
        @Size(max = 1000) String summary,
        @PositiveOrZero int durationSec,
        UUID audioAssetId,
        @Size(max = 500) String audioObjectKey,
        @Size(max = 100) String audioMimeType,
        @PositiveOrZero Long audioSizeBytes,
        Boolean published
) {
}
