package com.evolio.courseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Le nom de la catégorie est obligatoire") @Size(max = 100) String name,
        @Size(max = 1000) String description
) {
}
