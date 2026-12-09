package com.evolio.communityservice.dto;

import com.evolio.communityservice.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record ReportStatusRequest(
        @NotNull(message = "Le statut est obligatoire")
        ReportStatus status) {
}
