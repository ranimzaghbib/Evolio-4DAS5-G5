package com.evolio.courseservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Le nom de la catégorie est obligatoire") @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères") String name,
        @Size(max = 1000, message = "La description ne doit pas dépasser 1000 caractères") String description
) {
}
