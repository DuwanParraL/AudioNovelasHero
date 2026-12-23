package com.audionovelashero.api.moderation.service;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.dto.WorkSummaryResponse;
import com.audionovelashero.api.catalog.service.WorkLookupService;
import com.audionovelashero.api.catalog.service.WorkService;
import com.audionovelashero.api.chapters.domain.Chapter;
import com.audionovelashero.api.chapters.service.ChapterService;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.common.dto.PaginationUtils;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import com.audionovelashero.api.moderation.domain.ModerationReport;
import com.audionovelashero.api.moderation.domain.ReportStatus;
import com.audionovelashero.api.moderation.dto.CreateModerationReportRequest;
import com.audionovelashero.api.moderation.dto.ModerateWorkRequest;
import com.audionovelashero.api.moderation.dto.ModerationReportResponse;
import com.audionovelashero.api.moderation.dto.ResolveModerationReportRequest;
import com.audionovelashero.api.moderation.repository.ModerationReportRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ModerationService {

    private final ModerationReportRepository moderationReportRepository;
    private final WorkLookupService workLookupService;
    private final WorkService workService;
    private final ChapterService chapterService;
    private final UserRepository userRepository;

    public ModerationService(
            ModerationReportRepository moderationReportRepository,
            WorkLookupService workLookupService,
            WorkService workService,
            ChapterService chapterService,
            UserRepository userRepository
    ) {
        this.moderationReportRepository = moderationReportRepository;
        this.workLookupService = workLookupService;
        this.workService = workService;
        this.chapterService = chapterService;
        this.userRepository = userRepository;
    }

    @Transactional
    public ModerationReportResponse createReport(
            AuthenticatedUser principal,
            CreateModerationReportRequest request
    ) {
        User reporter = userRepository.findById(principal.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", principal.userId()));

        Work work = workLookupService.getWorkOrThrow(request.workId());

        Chapter chapter = null;
        if (request.chapterId() != null) {
            chapter = chapterService.getChapterWithWorkOrThrow(request.chapterId());
            if (!chapter.getWork().getId().equals(work.getId())) {
                throw new BusinessRuleException(
                        "El capítulo indicado no pertenece a la obra especificada."
                );
            }
        }

        ModerationReport report = new ModerationReport();
        report.setReporter(reporter);
        report.setWork(work);
        report.setChapter(chapter);
        report.setReason(request.reason());
        report.setDetails(trimToNull(request.details()));
        report.setStatus(ReportStatus.OPEN);

        ModerationReport saved = moderationReportRepository.save(report);
        return ModerationReportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ModerationReportResponse> listReports(
            ReportStatus status,
            int page,
            int pageSize
    ) {
        Pageable pageable = PaginationUtils.toPageable(page, pageSize, Sort.unsorted());
        Page<ModerationReport> reportPage = status == null
                ? moderationReportRepository.findAllByOrderByCreatedAtDesc(pageable)
                : moderationReportRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return PagedResponse.from(reportPage.map(ModerationReportResponse::from));
    }

    @Transactional
    public ModerationReportResponse resolveReport(
            UUID reportId,
            ResolveModerationReportRequest request,
            AuthenticatedUser moderator
    ) {
        if (request.status() == ReportStatus.OPEN) {
            throw new BusinessRuleException(
                    "Un reporte solo puede marcarse como RESOLVED o DISMISSED."
            );
        }

        ModerationReport report = moderationReportRepository.findDetailedById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Reporte", reportId));

        User moderatorUser = userRepository.findById(moderator.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", moderator.userId()));

        report.setStatus(request.status());
        report.setResolvedBy(moderatorUser);
        report.setResolvedAt(Instant.now());

        ModerationReport saved = moderationReportRepository.save(report);
        return ModerationReportResponse.from(saved);
    }

    @Transactional
    public WorkSummaryResponse moderateWork(UUID workId, ModerateWorkRequest request) {
        if (request.nsfw() == null && request.status() == null) {
            throw new BusinessRuleException(
                    "Debes indicar al menos 'nsfw' o 'status' para moderar la obra."
            );
        }
        return workService.applyModeration(workId, request.nsfw(), request.status());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
