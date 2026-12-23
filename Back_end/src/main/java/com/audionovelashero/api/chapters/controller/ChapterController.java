package com.audionovelashero.api.chapters.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.chapters.dto.ChapterResponse;
import com.audionovelashero.api.chapters.dto.ChapterStreamResponse;
import com.audionovelashero.api.chapters.dto.CreateChapterRequest;
import com.audionovelashero.api.chapters.dto.UpdateChapterRequest;
import com.audionovelashero.api.chapters.service.ChapterService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ChapterController {

    private final ChapterService chapterService;

    public ChapterController(ChapterService chapterService) {
        this.chapterService = chapterService;
    }

    @PostMapping("/works/{workId}/chapters")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChapterResponse> createChapter(
            @PathVariable UUID workId,
            @Valid @RequestBody CreateChapterRequest request
    ) {
        ChapterResponse response = chapterService.createChapter(workId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/works/{workId}/chapters/{chapterId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ChapterResponse> updateChapter(
            @PathVariable UUID workId,
            @PathVariable UUID chapterId,
            @Valid @RequestBody UpdateChapterRequest request
    ) {
        return ResponseEntity.ok(chapterService.updateChapter(workId, chapterId, request));
    }

    @DeleteMapping("/works/{workId}/chapters/{chapterId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteChapter(
            @PathVariable UUID workId,
            @PathVariable UUID chapterId
    ) {
        chapterService.deleteChapter(workId, chapterId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/chapters/{chapterId}/stream")
    public ResponseEntity<ChapterStreamResponse> getChapterStream(
            @PathVariable UUID chapterId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestHeader(value = "X-Age-Verified", required = false) String ageVerifiedHeader
    ) {
        return ResponseEntity.ok(chapterService.getChapterStream(chapterId, principal, ageVerifiedHeader));
    }
}
