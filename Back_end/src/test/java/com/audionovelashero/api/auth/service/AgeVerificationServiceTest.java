package com.audionovelashero.api.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.common.exception.AgeVerificationRequiredException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgeVerificationServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AgeVerificationService ageVerificationService;

    @Test
    void authenticatedUnverifiedUserIgnoresTrueHeader() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = buildPrincipal(userId);
        User user = buildUser(userId, null);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        boolean verified = ageVerificationService.isAgeVerified(principal, "true");

        assertThat(verified).isFalse();
    }

    @Test
    void authenticatedVerifiedUserReturnsTrueWithoutHeader() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = buildPrincipal(userId);
        User user = buildUser(userId, Instant.now());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        boolean verified = ageVerificationService.isAgeVerified(principal, null);

        assertThat(verified).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"true", " true ", "TRUE"})
    void anonymousVisitorWithTrueHeaderReturnsTrue(String headerValue) {
        boolean verified = ageVerificationService.isAgeVerified(null, headerValue);

        assertThat(verified).isTrue();
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"false", "0", "yes", "   "})
    void anonymousVisitorWithoutTrueHeaderReturnsFalse(String headerValue) {
        boolean verified = ageVerificationService.isAgeVerified(null, headerValue);

        assertThat(verified).isFalse();
        verifyNoInteractions(userRepository);
    }

    @Test
    void requireAgeVerifiedThrowsWhenUnverified() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = buildPrincipal(userId);
        User unverifiedUser = buildUser(userId, null);
        when(userRepository.findById(userId)).thenReturn(Optional.of(unverifiedUser));

        assertThatThrownBy(() -> ageVerificationService.requireAgeVerified(principal, "true"))
                .isInstanceOf(AgeVerificationRequiredException.class);

        assertThatThrownBy(() -> ageVerificationService.requireAgeVerified(null, "false"))
                .isInstanceOf(AgeVerificationRequiredException.class);
    }

    @Test
    void requireAgeVerifiedDoesNotThrowWhenVerified() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser principal = buildPrincipal(userId);
        User verifiedUser = buildUser(userId, Instant.now());
        when(userRepository.findById(userId)).thenReturn(Optional.of(verifiedUser));

        assertThatCode(() -> ageVerificationService.requireAgeVerified(principal, null))
                .doesNotThrowAnyException();

        assertThatCode(() -> ageVerificationService.requireAgeVerified(null, "true"))
                .doesNotThrowAnyException();
    }

    private AuthenticatedUser buildPrincipal(UUID userId) {
        return new AuthenticatedUser(
                userId,
                "reader_test",
                UserRole.USER,
                UUID.randomUUID().toString(),
                Instant.now().plusSeconds(3600)
        );
    }

    private User buildUser(UUID userId, Instant ageVerifiedAt) {
        User user = new User();
        user.setId(userId);
        user.setUsername("reader_test");
        user.setDisplayName("Reader Test");
        user.setPasswordHash("hashed");
        user.setRole(UserRole.USER);
        user.setActive(true);
        user.setAgeVerifiedAt(ageVerifiedAt);
        return user;
    }
}
