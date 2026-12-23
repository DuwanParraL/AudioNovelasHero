package com.audionovelashero.api.playback.dto;

import com.audionovelashero.api.playback.domain.PlaybackProgress;
import java.time.Instant;
import java.util.UUID;

public record PlaybackProgressResponse(
        UUID workId,
        UUID chapterId,
        int positionSec,
        int durationSec,
        boolean completed,
        Instant updatedAt
) {

    public static PlaybackProgressResponse from(PlaybackProgress progress) {
        return new PlaybackProgressResponse(
                progress.getWork().getId(),
                progress.getChapter().getId(),
                progress.getPositionSec(),
                progress.getDurationSec(),
                progress.isCompleted(),
                progress.getUpdatedAt()
        );
    }
}
