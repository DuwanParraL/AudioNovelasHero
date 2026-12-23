package com.audionovelashero.api.auth.service;

import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.common.exception.AgeVerificationRequiredException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgeVerificationService {

    private final UserRepository userRepository;

    public AgeVerificationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public boolean isAgeVerified(AuthenticatedUser principal, String ageVerifiedHeader) {
        if (principal != null) {
            return userRepository.findById(principal.userId())
                    .map(user -> user.getAgeVerifiedAt() != null)
                    .orElse(false);
        }
        return "true".equalsIgnoreCase(ageVerifiedHeader != null ? ageVerifiedHeader.trim() : null);
    }

    @Transactional(readOnly = true)
    public void requireAgeVerified(AuthenticatedUser principal, String ageVerifiedHeader) {
        if (!isAgeVerified(principal, ageVerifiedHeader)) {
            throw new AgeVerificationRequiredException();
        }
    }
}
