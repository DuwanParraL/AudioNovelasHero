package com.audionovelashero.api.auth.controller;

import com.audionovelashero.api.auth.dto.AgeVerificationResponse;
import com.audionovelashero.api.auth.dto.AuthSessionResponse;
import com.audionovelashero.api.auth.dto.LoginRequest;
import com.audionovelashero.api.auth.dto.RegisterRequest;
import com.audionovelashero.api.auth.dto.UserProfileResponse;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthSessionResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthSessionResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedUser principal) {
        authService.logout(principal);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(authService.getProfile(principal));
    }

    @PostMapping("/verify-age")
    public ResponseEntity<AgeVerificationResponse> verifyAge(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(authService.verifyAge(principal));
    }
}
