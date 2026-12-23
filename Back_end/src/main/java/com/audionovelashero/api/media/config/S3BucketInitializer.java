package com.audionovelashero.api.media.config;

import java.util.LinkedHashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
@ConditionalOnProperty(
        prefix = "app.storage.s3",
        name = "auto-create-buckets",
        havingValue = "true",
        matchIfMissing = true
)
public class S3BucketInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(S3BucketInitializer.class);

    private final S3Client s3Client;
    private final S3StorageProperties storageProperties;

    public S3BucketInitializer(S3Client s3Client, S3StorageProperties storageProperties) {
        this.s3Client = s3Client;
        this.storageProperties = storageProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        Set<String> buckets = new LinkedHashSet<>();
        addIfPresent(buckets, storageProperties.bucketAudio());
        addIfPresent(buckets, storageProperties.bucketCovers());

        for (String bucketName : buckets) {
            ensureBucketExists(bucketName);
        }
    }

    private void addIfPresent(Set<String> buckets, String bucketName) {
        if (bucketName != null && !bucketName.isBlank()) {
            buckets.add(bucketName.trim());
        }
    }

    private void ensureBucketExists(String bucketName) {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
            log.info("S3 bucket '{}' already exists.", bucketName);
        } catch (NoSuchBucketException ex) {
            createBucket(bucketName);
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                createBucket(bucketName);
            } else {
                throw ex;
            }
        }
    }

    private void createBucket(String bucketName) {
        try {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
            log.info("Created S3 bucket '{}'.", bucketName);
        } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException ex) {
            log.info("S3 bucket '{}' already exists (created concurrently).", bucketName);
        }
    }
}
