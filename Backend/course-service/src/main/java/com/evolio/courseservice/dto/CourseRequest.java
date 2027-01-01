package com.evolio.courseservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

// Corps de POST /api/courses et PUT /api/courses/{id}.
// Le statut n'est pas modifiable ici : il passe par /publish et /archive.
public record CourseRequest(
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 200, message = "Le titre ne doit pas dépasser 200 caractères") String title,
        @Size(max = 5000, message = "La description ne doit pas dépasser 5000 caractères") String description,
        @NotNull(message = "Le prix est obligatoire") @PositiveOrZero(message = "Le prix doit être positif ou nul") Double price,
        String level,
        String language,
        // Identifiant UserService du formateur (UUID)
        @NotNull(message = "L'identifiant du formateur est obligatoire")
        @Pattern(regexp = "[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}", message = "L'identifiant du formateur doit être un UUID")
        String instructorId,
        String categoryId,
        List<@Valid ModuleRequest> modules
) {
}
