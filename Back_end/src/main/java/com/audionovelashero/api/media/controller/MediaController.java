package com.audionovelashero.api.media.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.media.dto.MediaAssetResponse;
import com.audionovelashero.api.media.dto.PresignedUploadRequest;
import com.audionovelashero.api.media.dto.PresignedUploadResponse;
import com.audionovelashero.api.media.service.MediaService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/media")
@PreAuthorize("hasRole('ADMIN')")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping("/presigned-upload")
    public ResponseEntity<PresignedUploadResponse> createPresignedUpload(
            @Valid @RequestBody PresignedUploadRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        PresignedUploadResponse response = mediaService.createPresignedUpload(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{assetId}/confirm")
    public ResponseEntity<MediaAssetResponse> confirmUpload(@PathVariable UUID assetId) {
        return ResponseEntity.ok(mediaService.confirmUpload(assetId));
    }
}
