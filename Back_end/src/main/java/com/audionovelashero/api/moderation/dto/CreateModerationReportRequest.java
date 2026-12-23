package com.audionovelashero.api.moderation.dto;

import com.audionovelashero.api.moderation.domain.ReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateModerationReportRequest(
        @NotNull(message = "El identificador de la obra es obligatorio.")
        UUID workId,

        UUID chapterId,

        @NotNull(message = "El motivo del reporte es obligatorio.")
        ReportReason reason,

        @Size(max = 2000, message = "Los detalles no pueden superar los 2000 caracteres.")
        String details
) {
}
