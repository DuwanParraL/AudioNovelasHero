package com.audionovelashero.api.auth.service;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.dto.AgeVerificationResponse;
import com.audionovelashero.api.auth.dto.AuthSessionResponse;
import com.audionovelashero.api.auth.dto.LoginRequest;
import com.audionovelashero.api.auth.dto.RegisterRequest;
import com.audionovelashero.api.auth.dto.UserProfileResponse;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.auth.security.TokenDenylistService;
import com.audionovelashero.api.common.exception.ConflictException;
import com.audionovelashero.api.common.exception.UnauthorizedException;
import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String RESERVED_ADMIN_USERNAME = "admin";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Usuario o contraseña incorrectos.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenDenylistService tokenDenylistService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenDenylistService tokenDenylistService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenDenylistService = tokenDenylistService;
    }

    @Transactional
    public AuthSessionResponse register(RegisterRequest request) {
        String trimmedUsername = request.username().trim();
        String normalizedUsername = trimmedUsername.toLowerCase(Locale.ROOT);

        if (RESERVED_ADMIN_USERNAME.equals(normalizedUsername)) {
            throw new ConflictException(
                    "username-reserved",
                    "El nombre de usuario 'admin' está reservado."
            );
        }

        String normalizedEmail = normalizeOptionalEmail(request.email());
        String displayName = (request.displayName() == null || request.displayName().isBlank())
                ? trimmedUsername
                : request.displayName().trim();

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ConflictException(
                    "username-already-exists",
                    "El nombre de usuario ya está en uso."
            );
        }

        if (normalizedEmail != null && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException(
                    "email-already-exists",
                    "El correo electrónico ya está registrado."
            );
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setDisplayName(displayName);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        user.setActive(true);

        User saved = userRepository.save(user);
        JwtService.IssuedToken issued = jwtService.issueToken(saved);
        return new AuthSessionResponse(UserProfileResponse.from(saved), issued.token(), issued.expiresAt());
    }

    @Transactional(readOnly = true)
    public AuthSessionResponse login(LoginRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByUsernameIgnoreCase(normalizedUsername)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        JwtService.IssuedToken issued = jwtService.issueToken(user);
        return new AuthSessionResponse(UserProfileResponse.from(user), issued.token(), issued.expiresAt());
    }

    public void logout(AuthenticatedUser principal) {
        if (principal == null) {
            throw new UnauthorizedException("Se requiere autenticación para cerrar sesión.");
        }
        tokenDenylistService.deny(principal.jti(), principal.expiresAt());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(AuthenticatedUser principal) {
        User user = requireActiveUser(principal);
        return UserProfileResponse.from(user);
    }

    @Transactional
    public AgeVerificationResponse verifyAge(AuthenticatedUser principal) {
        User user = requireActiveUser(principal);
        if (user.getAgeVerifiedAt() == null) {
            user.setAgeVerifiedAt(Instant.now());
            user = userRepository.save(user);
        }
        return new AgeVerificationResponse(true, user.getAgeVerifiedAt());
    }

    private User requireActiveUser(AuthenticatedUser principal) {
        if (principal == null) {
            throw new UnauthorizedException("Se requiere autenticación para acceder a este recurso.");
        }
        return userRepository.findById(principal.userId())
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Usuario no encontrado o inactivo."));
    }

    private String normalizeOptionalEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
