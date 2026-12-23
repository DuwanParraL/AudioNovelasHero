package com.audionovelashero.api.catalog.dto;

import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.chapters.dto.ChapterResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record WorkDetailResponse(
        UUID id,
        String slug,
        String title,
        AuthorResponse author,
        String format,
        String genre,
        String shortSynopsis,
        String fullSynopsis,
        String narrator,
        BigDecimal rating,
        int ratingCount,
        long views,
        boolean isNsfw,
        String featured,
        WorkStatus status,
        Instant publishedAt,
        String coverObjectKey,
        String heroObjectKey,
        String coverUrl,
        String heroUrl,
        String coverVariant,
        List<ChapterResponse> chapters
) {

    public WorkDetailResponse {
        chapters = chapters != null ? List.copyOf(chapters) : List.of();
    }

    public static WorkDetailResponse from(
            Work work,
            String coverUrl,
            String heroUrl,
            List<ChapterResponse> chapters
    ) {
        return new WorkDetailResponse(
                work.getId(),
                work.getSlug(),
                work.getTitle(),
                AuthorResponse.from(work.getAuthor()),
                work.getFormat().name().toLowerCase(Locale.ROOT),
                work.getGenre().name().toLowerCase(Locale.ROOT),
                work.getShortSynopsis(),
                work.getFullSynopsis(),
                work.getNarrator(),
                work.getRatingAvg(),
                work.getRatingCount(),
                work.getViewsCount(),
                work.isNsfw(),
                work.getFeaturedSlot() != null
                        ? work.getFeaturedSlot().name().toLowerCase(Locale.ROOT)
                        : null,
                work.getStatus(),
                work.getPublishedAt(),
                work.getCoverObjectKey(),
                work.getHeroObjectKey(),
                coverUrl,
                heroUrl,
                work.getCoverVariant(),
                chapters
        );
    }
}
