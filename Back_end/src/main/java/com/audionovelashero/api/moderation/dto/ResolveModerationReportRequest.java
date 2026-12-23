package com.audionovelashero.api.moderation.dto;

import com.audionovelashero.api.moderation.domain.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record ResolveModerationReportRequest(
        @NotNull(message = "El estado de resolución del reporte es obligatorio.")
        ReportStatus status
) {
}
