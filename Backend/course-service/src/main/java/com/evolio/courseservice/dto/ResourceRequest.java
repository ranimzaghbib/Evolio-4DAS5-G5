package com.evolio.courseservice.dto;

import com.evolio.courseservice.entity.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ResourceRequest(
        @NotBlank(message = "Le titre de la ressource est obligatoire") String title,
        String description,
        @NotNull(message = "Le type de ressource est obligatoire") ResourceType type,
        @NotBlank(message = "L'URL de la ressource est obligatoire") String url,
        @PositiveOrZero(message = "La position doit être positive ou nulle") Integer position
) {
}
