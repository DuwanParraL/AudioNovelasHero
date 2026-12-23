package com.audionovelashero.api.media.dto;

import com.audionovelashero.api.media.domain.MediaAsset;
import com.audionovelashero.api.media.domain.MediaAssetStatus;
import com.audionovelashero.api.media.domain.MediaPurpose;
import java.time.Instant;
import java.util.UUID;

public record MediaAssetResponse(
        UUID assetId,
        String bucketName,
        String objectKey,
        MediaPurpose purpose,
        String contentType,
        long sizeBytes,
        MediaAssetStatus status,
        Instant confirmedAt,
        Instant createdAt
) {

    public static MediaAssetResponse from(MediaAsset asset) {
        return new MediaAssetResponse(
                asset.getId(),
                asset.getBucketName(),
                asset.getObjectKey(),
                asset.getPurpose(),
                asset.getContentType(),
                asset.getSizeBytes(),
                asset.getStatus(),
                asset.getConfirmedAt(),
                asset.getCreatedAt()
        );
    }
}
