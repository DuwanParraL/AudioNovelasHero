package com.audionovelashero.api.auth.security;

import com.audionovelashero.api.auth.config.JwtProperties;
import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE = "role";

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;
    private final JwtProperties jwtProperties;

    public JwtService(JwtEncoder jwtEncoder, JwtDecoder jwtDecoder, JwtProperties jwtProperties) {
        this.jwtEncoder = jwtEncoder;
        this.jwtDecoder = jwtDecoder;
        this.jwtProperties = jwtProperties;
    }

    public IssuedToken issueToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(jwtProperties.expirationSeconds());
        String jti = UUID.randomUUID().toString();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(jti)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(CLAIM_USERNAME, user.getUsername())
                .claim(CLAIM_ROLE, user.getRole().name())
                .build();

        String tokenValue = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(tokenValue, expiresAt, jti);
    }

    public AuthenticatedUser parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("JWT token must not be blank.");
        }

        Jwt jwt = jwtDecoder.decode(token);

        UUID userId = UUID.fromString(requireNonBlank(jwt.getSubject(), "sub"));
        String jti = requireNonBlank(jwt.getId(), "jti");
        String username = requireNonBlank(jwt.getClaimAsString(CLAIM_USERNAME), CLAIM_USERNAME);
        UserRole role = UserRole.valueOf(requireNonBlank(jwt.getClaimAsString(CLAIM_ROLE), CLAIM_ROLE));

        Instant expiresAt = jwt.getExpiresAt();
        if (expiresAt == null) {
            throw new IllegalArgumentException("Missing required JWT claim: exp");
        }

        return new AuthenticatedUser(userId, username, role, jti, expiresAt);
    }

    private String requireNonBlank(String value, String claimName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required JWT claim: " + claimName);
        }
        return value;
    }

    public record IssuedToken(String token, Instant expiresAt, String jti) {
    }
}
