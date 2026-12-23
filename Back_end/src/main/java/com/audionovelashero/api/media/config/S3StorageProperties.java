package com.audionovelashero.api.media.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage.s3")
public record S3StorageProperties(
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        String bucketAudio,
        String bucketCovers,
        boolean pathStyleAccess,
        boolean autoCreateBuckets,
        long presignUploadTtlMinutes,
        long presignStreamTtlMinutes,
        long maxAudioSizeBytes,
        long maxImageSizeBytes
) {
}
