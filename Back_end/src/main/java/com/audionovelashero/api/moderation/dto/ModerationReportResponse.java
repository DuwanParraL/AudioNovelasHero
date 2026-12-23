package com.audionovelashero.api.moderation.dto;

import com.audionovelashero.api.moderation.domain.ModerationReport;
import com.audionovelashero.api.moderation.domain.ReportReason;
import com.audionovelashero.api.moderation.domain.ReportStatus;
import java.time.Instant;
import java.util.UUID;

public record ModerationReportResponse(
        UUID id,
        UUID reporterId,
        UUID workId,
        String workTitle,
        UUID chapterId,
        ReportReason reason,
        String details,
        ReportStatus status,
        UUID resolvedById,
        Instant resolvedAt,
        Instant createdAt
) {

    public static ModerationReportResponse from(ModerationReport report) {
        return new ModerationReportResponse(
                report.getId(),
                report.getReporter().getId(),
                report.getWork().getId(),
                report.getWork().getTitle(),
                report.getChapter() != null ? report.getChapter().getId() : null,
                report.getReason(),
                report.getDetails(),
                report.getStatus(),
                report.getResolvedBy() != null ? report.getResolvedBy().getId() : null,
                report.getResolvedAt(),
                report.getCreatedAt()
        );
    }
}
