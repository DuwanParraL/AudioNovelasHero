package com.audionovelashero.api.moderation.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.catalog.dto.WorkSummaryResponse;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.moderation.domain.ReportStatus;
import com.audionovelashero.api.moderation.dto.CreateModerationReportRequest;
import com.audionovelashero.api.moderation.dto.ModerateWorkRequest;
import com.audionovelashero.api.moderation.dto.ModerationReportResponse;
import com.audionovelashero.api.moderation.dto.ResolveModerationReportRequest;
import com.audionovelashero.api.moderation.service.ModerationService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/moderation")
public class ModerationController {

    private final ModerationService moderationService;

    public ModerationController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @PostMapping("/reports")
    public ResponseEntity<ModerationReportResponse> createReport(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateModerationReportRequest request
    ) {
        ModerationReportResponse response = moderationService.createReport(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<PagedResponse<ModerationReportResponse>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int pageSize
    ) {
        return ResponseEntity.ok(moderationService.listReports(status, page, pageSize));
    }

    @PatchMapping("/reports/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<ModerationReportResponse> resolveReport(
            @PathVariable UUID id,
            @Valid @RequestBody ResolveModerationReportRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(moderationService.resolveReport(id, request, principal));
    }

    @PatchMapping("/works/{workId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<WorkSummaryResponse> moderateWork(
            @PathVariable UUID workId,
            @Valid @RequestBody ModerateWorkRequest request
    ) {
        return ResponseEntity.ok(moderationService.moderateWork(workId, request));
    }
}
