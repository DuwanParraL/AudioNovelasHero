package com.audionovelashero.api.auth.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, AdminSeederProperties.class})
public class AuthCryptoConfig {

    private static final int MIN_HMAC_KEY_BYTES = 32;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties jwtProperties) {
        SecretKey secretKey = buildHmacSecretKey(jwtProperties);
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties jwtProperties) {
        SecretKey secretKey = buildHmacSecretKey(jwtProperties);
        return NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    private SecretKey buildHmacSecretKey(JwtProperties jwtProperties) {
        if (jwtProperties == null || jwtProperties.secret() == null || jwtProperties.secret().isBlank()) {
            throw new IllegalStateException("app.jwt.secret must not be blank and must be at least 32 UTF-8 bytes.");
        }
        byte[] keyBytes = jwtProperties.secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_HMAC_KEY_BYTES) {
            throw new IllegalStateException(
                    "app.jwt.secret must be at least 32 UTF-8 bytes (256 bits) for HS256 signing."
            );
        }
        if (jwtProperties.expirationSeconds() <= 0) {
            throw new IllegalStateException("app.jwt.expiration-seconds must be greater than zero.");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }
}
