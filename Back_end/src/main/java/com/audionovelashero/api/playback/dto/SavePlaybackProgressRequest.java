package com.audionovelashero.api.playback.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record SavePlaybackProgressRequest(
        @PositiveOrZero int positionSec,
        @PositiveOrZero int durationSec,
        boolean completed,
        @NotBlank
        @Pattern(
                regexp = "^(interval-30s|pause|chapter-change|complete)$",
                message = "Motivo inválido."
        )
        String reason
) {
}
