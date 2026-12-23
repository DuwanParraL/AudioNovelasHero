package com.audionovelashero.api.common.health;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record HealthResponse(
        String status,
        Instant timestamp,
        Map<String, String> components
) {

    public HealthResponse {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        Objects.requireNonNull(components, "components must not be null");
        components = Collections.unmodifiableMap(new LinkedHashMap<>(components));
    }
}
