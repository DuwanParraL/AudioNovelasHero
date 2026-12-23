package com.audionovelashero.api.media.dto;

import com.audionovelashero.api.media.domain.MediaAssetStatus;
import java.time.Instant;
import java.util.UUID;

public record PresignedUploadResponse(
        UUID assetId,
        String bucketName,
        String objectKey,
        String uploadUrl,
        String contentType,
        Instant expiresAt,
        MediaAssetStatus status
) {
}
