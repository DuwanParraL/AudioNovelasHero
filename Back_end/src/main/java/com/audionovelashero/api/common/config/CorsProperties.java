package com.audionovelashero.api.common.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public static final String DEFAULT_ALLOWED_ORIGIN = "http://localhost:3000";

    public CorsProperties {
        List<String> normalized = allowedOrigins == null
                ? List.of()
                : allowedOrigins.stream()
                        .filter(origin -> origin != null && !origin.isBlank())
                        .flatMap(origin -> Arrays.stream(origin.split(",")))
                        .map(String::trim)
                        .filter(origin -> !origin.isBlank())
                        .distinct()
                        .toList();

        allowedOrigins = normalized.isEmpty()
                ? List.of(DEFAULT_ALLOWED_ORIGIN)
                : normalized;
    }
}
