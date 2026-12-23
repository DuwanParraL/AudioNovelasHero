package com.audionovelashero.api.media.service;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import com.audionovelashero.api.media.config.S3StorageProperties;
import com.audionovelashero.api.media.domain.MediaAsset;
import com.audionovelashero.api.media.domain.MediaAssetStatus;
import com.audionovelashero.api.media.domain.MediaPurpose;
import com.audionovelashero.api.media.dto.MediaAssetResponse;
import com.audionovelashero.api.media.dto.PresignedUploadRequest;
import com.audionovelashero.api.media.dto.PresignedUploadResponse;
import com.audionovelashero.api.media.dto.PresignedUrlResult;
import com.audionovelashero.api.media.repository.MediaAssetRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Service
public class MediaService {

    private static final Map<String, String> AUDIO_MIME_EXTENSIONS = Map.of(
            "audio/mpeg", "mp3",
            "audio/mp4", "m4a",
            "audio/ogg", "ogg"
    );

    private static final Map<String, String> IMAGE_MIME_EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/webp", "webp"
    );

    private final MediaAssetRepository mediaAssetRepository;
    private final UserRepository userRepository;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3StorageProperties storageProperties;

    public MediaService(
            MediaAssetRepository mediaAssetRepository,
            UserRepository userRepository,
            S3Client s3Client,
            S3Presigner s3Presigner,
            S3StorageProperties storageProperties
    ) {
        this.mediaAssetRepository = mediaAssetRepository;
        this.userRepository = userRepository;
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.storageProperties = storageProperties;
    }

    @Transactional
    public PresignedUploadResponse createPresignedUpload(
            PresignedUploadRequest request,
            AuthenticatedUser uploader
    ) {
        String normalizedContentType = request.contentType().trim().toLowerCase(Locale.ROOT);
        MediaPurpose purpose = request.purpose();

        String extension = validateAndResolveExtension(normalizedContentType, purpose);
        long maxAllowedBytes = resolveMaxAllowedBytes(purpose);
        if (request.sizeBytes() > maxAllowedBytes) {
            throw new BusinessRuleException(
                    "El tamaño del archivo (%d bytes) excede el máximo permitido (%d bytes) para %s."
                            .formatted(request.sizeBytes(), maxAllowedBytes, purpose)
            );
        }

        User uploaderEntity = userRepository.findById(uploader.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", uploader.userId()));

        String bucketName = resolveBucketName(purpose);
        String objectKey = generateObjectKey(purpose, extension);

        MediaAsset asset = new MediaAsset();
        asset.setBucketName(bucketName);
        asset.setObjectKey(objectKey);
        asset.setPurpose(purpose);
        asset.setContentType(normalizedContentType);
        asset.setSizeBytes(request.sizeBytes());
        asset.setStatus(MediaAssetStatus.PENDING);
        asset.setUploadedBy(uploaderEntity);

        MediaAsset savedAsset = mediaAssetRepository.save(asset);

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .contentType(normalizedContentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(storageProperties.presignUploadTtlMinutes()))
                .putObjectRequest(putObjectRequest)
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(presignRequest);

        return new PresignedUploadResponse(
                savedAsset.getId(),
                savedAsset.getBucketName(),
                savedAsset.getObjectKey(),
                presigned.url().toString(),
                savedAsset.getContentType(),
                presigned.expiration(),
                savedAsset.getStatus()
        );
    }

    @Transactional
    public MediaAssetResponse confirmUpload(UUID assetId) {
        MediaAsset asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso multimedia", assetId));

        if (asset.getStatus() == MediaAssetStatus.READY) {
            return MediaAssetResponse.from(asset);
        }
        if (asset.getStatus() == MediaAssetStatus.DELETED) {
            throw new BusinessRuleException("No se puede confirmar un recurso multimedia eliminado.");
        }

        HeadObjectResponse headResponse = headObjectOrThrow(asset.getBucketName(), asset.getObjectKey());
        Long actualSize = headResponse.contentLength();
        long maxAllowedBytes = resolveMaxAllowedBytes(asset.getPurpose());

        if (actualSize == null || actualSize <= 0) {
            throw new BusinessRuleException("El archivo subido en S3 está vacío o no reporta un tamaño válido.");
        }
        if (actualSize > maxAllowedBytes) {
            throw new BusinessRuleException(
                    "El tamaño real del archivo (%d bytes) excede el máximo permitido (%d bytes) para %s."
                            .formatted(actualSize, maxAllowedBytes, asset.getPurpose())
            );
        }

        asset.setSizeBytes(actualSize);
        asset.setStatus(MediaAssetStatus.READY);
        asset.setConfirmedAt(Instant.now());

        MediaAsset savedAsset = mediaAssetRepository.save(asset);
        return MediaAssetResponse.from(savedAsset);
    }

    public PresignedUrlResult generateAudioStreamUrl(String audioObjectKey) {
        if (audioObjectKey == null || audioObjectKey.isBlank()) {
            throw new BusinessRuleException("La clave del archivo de audio no puede estar vacía.");
        }

        PresignedGetObjectRequest presigned = presignGetObject(
                storageProperties.bucketAudio(),
                audioObjectKey
        );
        return new PresignedUrlResult(presigned.url().toString(), presigned.expiration());
    }

    public String generateCoverUrl(String coverObjectKey) {
        if (coverObjectKey == null || coverObjectKey.isBlank()) {
            return null;
        }

        return presignGetObject(storageProperties.bucketCovers(), coverObjectKey)
                .url()
                .toString();
    }

    @Transactional(readOnly = true)
    public MediaAsset getReadyAsset(UUID assetId, MediaPurpose expectedPurpose) {
        MediaAsset asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso multimedia", assetId));

        if (asset.getPurpose() != expectedPurpose) {
            throw new BusinessRuleException(
                    "El recurso multimedia '%s' no corresponde al propósito esperado (%s)."
                            .formatted(assetId, expectedPurpose)
            );
        }
        if (asset.getStatus() != MediaAssetStatus.READY) {
            throw new BusinessRuleException(
                    "El recurso multimedia '%s' no está listo para su uso (estado actual: %s)."
                            .formatted(assetId, asset.getStatus())
            );
        }

        return asset;
    }

    @Transactional(readOnly = true)
    public Optional<MediaAsset> findReadyAssetByObjectKey(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return Optional.empty();
        }

        return mediaAssetRepository.findByObjectKey(objectKey)
                .filter(asset -> asset.getStatus() == MediaAssetStatus.READY);
    }

    private PresignedGetObjectRequest presignGetObject(String bucketName, String objectKey) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(storageProperties.presignStreamTtlMinutes()))
                .getObjectRequest(getObjectRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest);
    }

    private HeadObjectResponse headObjectOrThrow(String bucketName, String objectKey) {
        try {
            return s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build());
        } catch (NoSuchKeyException ex) {
            throw new BusinessRuleException(
                    "El archivo no se encontró en el almacenamiento S3 para confirmar la subida."
            );
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new BusinessRuleException(
                        "El archivo no se encontró en el almacenamiento S3 para confirmar la subida."
                );
            }
            throw ex;
        }
    }

    private String validateAndResolveExtension(String normalizedContentType, MediaPurpose purpose) {
        Map<String, String> allowed = switch (purpose) {
            case CHAPTER_AUDIO -> AUDIO_MIME_EXTENSIONS;
            case WORK_COVER, WORK_HERO -> IMAGE_MIME_EXTENSIONS;
        };

        String extension = allowed.get(normalizedContentType);
        if (extension == null) {
            throw new BusinessRuleException(
                    "Tipo de contenido '%s' no permitido para el propósito %s."
                            .formatted(normalizedContentType, purpose)
            );
        }
        return extension;
    }

    private String resolveBucketName(MediaPurpose purpose) {
        return switch (purpose) {
            case CHAPTER_AUDIO -> storageProperties.bucketAudio();
            case WORK_COVER, WORK_HERO -> storageProperties.bucketCovers();
        };
    }

    private long resolveMaxAllowedBytes(MediaPurpose purpose) {
        return switch (purpose) {
            case CHAPTER_AUDIO -> storageProperties.maxAudioSizeBytes();
            case WORK_COVER, WORK_HERO -> storageProperties.maxImageSizeBytes();
        };
    }

    private String generateObjectKey(MediaPurpose purpose, String extension) {
        String prefix = switch (purpose) {
            case CHAPTER_AUDIO -> "chapters/audio";
            case WORK_COVER -> "works/covers";
            case WORK_HERO -> "works/heroes";
        };
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return "%s/%04d/%02d/%s.%s".formatted(
                prefix,
                today.getYear(),
                today.getMonthValue(),
                UUID.randomUUID(),
                extension
        );
    }
}
