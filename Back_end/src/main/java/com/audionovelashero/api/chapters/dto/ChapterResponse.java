package com.audionovelashero.api.chapters.dto;

import com.audionovelashero.api.chapters.domain.Chapter;
import java.time.Instant;
import java.util.UUID;

public record ChapterResponse(
        UUID id,
        UUID workId,
        int order,
        String title,
        String summary,
        int durationSec,
        boolean isPremium,
        String audioObjectKey,
        String audioMimeType,
        Long audioSizeBytes,
        boolean published,
        Instant createdAt
) {

    public static ChapterResponse from(Chapter chapter) {
        return from(chapter, chapter.getWork().getId());
    }

    public static ChapterResponse from(Chapter chapter, UUID workId) {
        return new ChapterResponse(
                chapter.getId(),
                workId,
                chapter.getChapterOrder(),
                chapter.getTitle(),
                chapter.getSummary(),
                chapter.getDurationSec(),
                false,
                chapter.getAudioObjectKey(),
                chapter.getAudioMimeType(),
                chapter.getAudioSizeBytes(),
                chapter.isPublished(),
                chapter.getCreatedAt()
        );
    }
}
