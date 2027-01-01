package com.evolio.courseservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

public record ModuleRequest(
        @NotBlank(message = "Le titre du module est obligatoire") String title,
        String description,
        @PositiveOrZero(message = "La position doit être positive ou nulle") Integer position,
        List<@Valid ResourceRequest> resources
) {
}
