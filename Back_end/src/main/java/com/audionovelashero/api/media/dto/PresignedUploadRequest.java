package com.audionovelashero.api.media.dto;

import com.audionovelashero.api.media.domain.MediaPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PresignedUploadRequest(
        @NotBlank @Size(max = 255) String filename,
        @NotBlank @Size(max = 100) String contentType,
        @Positive long sizeBytes,
        @NotNull MediaPurpose purpose
) {
}
