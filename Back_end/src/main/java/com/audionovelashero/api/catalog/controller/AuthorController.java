package com.audionovelashero.api.catalog.controller;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.catalog.dto.AuthorFollowResponse;
import com.audionovelashero.api.catalog.dto.AuthorResponse;
import com.audionovelashero.api.catalog.dto.CreateAuthorRequest;
import com.audionovelashero.api.catalog.service.AuthorService;
import com.audionovelashero.api.common.dto.PagedResponse;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/authors")
public class AuthorController {

    private final AuthorService authorService;

    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AuthorResponse> createAuthor(@Valid @RequestBody CreateAuthorRequest request) {
        AuthorResponse response = authorService.createAuthor(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagedResponse<AuthorResponse>> listAuthors(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int pageSize
    ) {
        return ResponseEntity.ok(authorService.listAuthors(page, pageSize));
    }

    @GetMapping("/followed")
    public ResponseEntity<PagedResponse<AuthorResponse>> listFollowedAuthors(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "24") int pageSize
    ) {
        return ResponseEntity.ok(authorService.listFollowedAuthors(principal, page, pageSize));
    }

    @PostMapping("/{authorId}/follow")
    public ResponseEntity<AuthorFollowResponse> followAuthor(
            @PathVariable UUID authorId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(authorService.followAuthor(authorId, principal));
    }

    @DeleteMapping("/{authorId}/follow")
    public ResponseEntity<AuthorFollowResponse> unfollowAuthor(
            @PathVariable UUID authorId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(authorService.unfollowAuthor(authorId, principal));
    }
}
