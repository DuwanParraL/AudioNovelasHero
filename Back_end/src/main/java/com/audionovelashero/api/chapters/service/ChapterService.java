package com.audionovelashero.api.chapters.service;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.service.AgeVerificationService;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.catalog.service.WorkLookupService;
import com.audionovelashero.api.chapters.domain.Chapter;
import com.audionovelashero.api.chapters.dto.ChapterResponse;
import com.audionovelashero.api.chapters.dto.ChapterStreamResponse;
import com.audionovelashero.api.chapters.dto.CreateChapterRequest;
import com.audionovelashero.api.chapters.dto.UpdateChapterRequest;
import com.audionovelashero.api.chapters.repository.ChapterRepository;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import com.audionovelashero.api.common.exception.ConflictException;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import com.audionovelashero.api.media.domain.MediaAsset;
import com.audionovelashero.api.media.domain.MediaPurpose;
import com.audionovelashero.api.media.dto.PresignedUrlResult;
import com.audionovelashero.api.media.service.MediaService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChapterService {

    private final ChapterRepository chapterRepository;
    private final WorkLookupService workLookupService;
    private final MediaService mediaService;
    private final AgeVerificationService ageVerificationService;

    public ChapterService(
            ChapterRepository chapterRepository,
            WorkLookupService workLookupService,
            MediaService mediaService,
            AgeVerificationService ageVerificationService
    ) {
        this.chapterRepository = chapterRepository;
        this.workLookupService = workLookupService;
        this.mediaService = mediaService;
        this.ageVerificationService = ageVerificationService;
    }

    @Transactional(readOnly = true)
    public List<ChapterResponse> listPublishedChapters(UUID workId) {
        return chapterRepository.findByWorkIdAndPublishedTrueOrderByChapterOrderAsc(workId)
                .stream()
                .map(chapter -> ChapterResponse.from(chapter, workId))
                .toList();
    }

    @Transactional(readOnly = true)
    public Chapter getChapterWithWorkOrThrow(UUID chapterId) {
        return chapterRepository.findWithWorkById(chapterId)
                .orElseThrow(() -> new ResourceNotFoundException("Capítulo", chapterId));
    }

    @Transactional
    public ChapterResponse createChapter(UUID workId, CreateChapterRequest request) {
        Work work = workLookupService.getWorkOrThrow(workId);

        if (chapterRepository.existsByWorkIdAndChapterOrder(workId, request.order())) {
            throw new ConflictException(
                    "Ya existe un capítulo con el orden %d para esta obra.".formatted(request.order())
            );
        }

        Chapter chapter = new Chapter();
        chapter.setWork(work);
        chapter.setChapterOrder(request.order());
        chapter.setTitle(request.title().trim());
        chapter.setSummary(trimToNull(request.summary()));
        chapter.setDurationSec(request.durationSec());
        applyAudioMetadata(
                chapter,
                request.audioAssetId(),
                request.audioObjectKey(),
                request.audioMimeType(),
                request.audioSizeBytes(),
                false
        );
        chapter.setPublished(request.published() != null ? request.published() : true);

        Chapter saved = chapterRepository.save(chapter);
        return ChapterResponse.from(saved, workId);
    }

    @Transactional
    public ChapterResponse updateChapter(UUID workId, UUID chapterId, UpdateChapterRequest request) {
        Chapter chapter = chapterRepository.findByIdAndWorkId(chapterId, workId)
                .orElseThrow(() -> new ResourceNotFoundException("Capítulo", chapterId));

        if (chapterRepository.existsByWorkIdAndChapterOrderAndIdNot(workId, request.order(), chapterId)) {
            throw new ConflictException(
                    "Ya existe otro capítulo con el orden %d para esta obra.".formatted(request.order())
            );
        }

        chapter.setChapterOrder(request.order());
        chapter.setTitle(request.title().trim());
        chapter.setSummary(trimToNull(request.summary()));
        chapter.setDurationSec(request.durationSec());
        applyAudioMetadata(
                chapter,
                request.audioAssetId(),
                request.audioObjectKey(),
                request.audioMimeType(),
                request.audioSizeBytes(),
                true
        );
        if (request.published() != null) {
            chapter.setPublished(request.published());
        }

        Chapter saved = chapterRepository.save(chapter);
        return ChapterResponse.from(saved, workId);
    }

    @Transactional
    public void deleteChapter(UUID workId, UUID chapterId) {
        Chapter chapter = chapterRepository.findByIdAndWorkId(chapterId, workId)
                .orElseThrow(() -> new ResourceNotFoundException("Capítulo", chapterId));
        chapterRepository.delete(chapter);
    }

    @Transactional(readOnly = true)
    public ChapterStreamResponse getChapterStream(
            UUID chapterId,
            AuthenticatedUser principal,
            String ageVerifiedHeader
    ) {
        Chapter chapter = chapterRepository.findWithWorkById(chapterId)
                .orElseThrow(() -> new ResourceNotFoundException("Capítulo", chapterId));
        Work work = chapter.getWork();

        if (!chapter.isPublished()
                || work.getStatus() != WorkStatus.PUBLISHED
                || work.getFormat() != WorkFormat.AUDIOBOOK) {
            throw new ResourceNotFoundException("Capítulo", chapterId);
        }

        if (work.isNsfw()) {
            ageVerificationService.requireAgeVerified(principal, ageVerifiedHeader);
        }

        String audioObjectKey = chapter.getAudioObjectKey();
        if (audioObjectKey == null || audioObjectKey.isBlank()) {
            throw new BusinessRuleException(
                    "El capítulo no cuenta con un archivo de audio disponible para reproducción."
            );
        }

        PresignedUrlResult presigned = mediaService.generateAudioStreamUrl(audioObjectKey);
        return new ChapterStreamResponse(
                chapter.getId(),
                work.getId(),
                presigned.url(),
                presigned.expiresAt(),
                chapter.getDurationSec(),
                chapter.getAudioMimeType(),
                chapter.getAudioSizeBytes()
        );
    }

    private void applyAudioMetadata(
            Chapter chapter,
            UUID audioAssetId,
            String audioObjectKey,
            String audioMimeType,
            Long audioSizeBytes,
            boolean preserveExistingWhenOmitted
    ) {
        if (audioAssetId != null) {
            MediaAsset asset = mediaService.getReadyAsset(audioAssetId, MediaPurpose.CHAPTER_AUDIO);
            chapter.setAudioObjectKey(asset.getObjectKey());
            chapter.setAudioMimeType(asset.getContentType());
            chapter.setAudioSizeBytes(asset.getSizeBytes());
            return;
        }

        if (audioObjectKey != null && !audioObjectKey.isBlank()) {
            String trimmedKey = audioObjectKey.trim();
            Optional<MediaAsset> readyAsset = mediaService.findReadyAssetByObjectKey(trimmedKey);
            boolean sameKey = trimmedKey.equals(chapter.getAudioObjectKey());

            String resolvedMime = trimToNull(audioMimeType);
            if (resolvedMime == null) {
                resolvedMime = readyAsset.map(MediaAsset::getContentType)
                        .orElse(preserveExistingWhenOmitted && sameKey ? chapter.getAudioMimeType() : null);
            }

            Long resolvedSize = audioSizeBytes;
            if (resolvedSize == null) {
                resolvedSize = readyAsset.map(MediaAsset::getSizeBytes)
                        .orElse(preserveExistingWhenOmitted && sameKey ? chapter.getAudioSizeBytes() : null);
            }

            chapter.setAudioObjectKey(trimmedKey);
            chapter.setAudioMimeType(resolvedMime);
            chapter.setAudioSizeBytes(resolvedSize);
            return;
        }

        if (!preserveExistingWhenOmitted) {
            chapter.setAudioObjectKey(null);
            chapter.setAudioMimeType(trimToNull(audioMimeType));
            chapter.setAudioSizeBytes(audioSizeBytes);
        } else {
            if (audioMimeType != null) {
                chapter.setAudioMimeType(trimToNull(audioMimeType));
            }
            if (audioSizeBytes != null) {
                chapter.setAudioSizeBytes(audioSizeBytes);
            }
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
