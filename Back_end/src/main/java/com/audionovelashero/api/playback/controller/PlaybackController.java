package com.audionovelashero.api.playback.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.playback.dto.PlaybackProgressResponse;
import com.audionovelashero.api.playback.dto.SavePlaybackProgressRequest;
import com.audionovelashero.api.playback.service.PlaybackService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/playback/progress")
public class PlaybackController {

    private final PlaybackService playbackService;

    public PlaybackController(PlaybackService playbackService) {
        this.playbackService = playbackService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<PlaybackProgressResponse>> getProgress(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int pageSize,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(playbackService.getProgress(principal, page, pageSize));
    }

    @PutMapping("/{chapterId}")
    public ResponseEntity<PlaybackProgressResponse> saveProgress(
            @PathVariable UUID chapterId,
            @Valid @RequestBody SavePlaybackProgressRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(playbackService.saveProgress(principal, chapterId, request));
    }
}
