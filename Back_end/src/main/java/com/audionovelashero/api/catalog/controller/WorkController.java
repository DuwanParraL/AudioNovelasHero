package com.audionovelashero.api.catalog.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.dto.CreateWorkRequest;
import com.audionovelashero.api.catalog.dto.FeaturedWorksResponse;
import com.audionovelashero.api.catalog.dto.UpdateWorkRequest;
import com.audionovelashero.api.catalog.dto.WorkDetailResponse;
import com.audionovelashero.api.catalog.dto.WorkSummaryResponse;
import com.audionovelashero.api.catalog.service.WorkService;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/works")
public class WorkController {

    private final WorkService workService;

    public WorkController(WorkService workService) {
        this.workService = workService;
    }

    @GetMapping("/featured")
    public ResponseEntity<FeaturedWorksResponse> getFeaturedWorks(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestHeader(value = "X-Age-Verified", required = false) String ageVerifiedHeader
    ) {
        return ResponseEntity.ok(workService.getFeaturedWorks(principal, ageVerifiedHeader));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<WorkSummaryResponse>> searchWorks(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String genre,
            @RequestParam(defaultValue = "popular") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int pageSize,
            @RequestParam(required = false) Boolean includeNsfw,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestHeader(value = "X-Age-Verified", required = false) String ageVerifiedHeader
    ) {
        WorkGenre parsedGenre = parseGenre(genre);
        return ResponseEntity.ok(workService.searchWorks(
                query,
                parsedGenre,
                sort,
                page,
                pageSize,
                includeNsfw,
                principal,
                ageVerifiedHeader
        ));
    }

    @GetMapping("/{workId}")
    public ResponseEntity<WorkDetailResponse> getWorkDetail(
            @PathVariable UUID workId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestHeader(value = "X-Age-Verified", required = false) String ageVerifiedHeader
    ) {
        return ResponseEntity.ok(workService.getWorkDetail(workId, principal, ageVerifiedHeader));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkSummaryResponse> createWork(@Valid @RequestBody CreateWorkRequest request) {
        WorkSummaryResponse response = workService.createWork(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{workId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkSummaryResponse> updateWork(
            @PathVariable UUID workId,
            @Valid @RequestBody UpdateWorkRequest request
    ) {
        return ResponseEntity.ok(workService.updateWork(workId, request));
    }

    private WorkGenre parseGenre(String rawGenre) {
        if (rawGenre == null || rawGenre.isBlank()) {
            return null;
        }
        String normalized = rawGenre.trim();
        if ("all".equalsIgnoreCase(normalized)) {
            return null;
        }
        try {
            return WorkGenre.valueOf(normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleException(
                    HttpStatus.BAD_REQUEST,
                    "invalid-genre",
                    "Género inválido",
                    "El género '%s' no es válido.".formatted(normalized)
            );
        }
    }
}
