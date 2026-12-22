package com.evolio.courseservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

// Corps de POST /api/courses et PUT /api/courses/{id}.
// Le statut n'est pas modifiable ici : il passe par /publish et /archive.
public record CourseRequest(
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 200) String title,
        @Size(max = 5000) String description,
        @NotNull(message = "Le prix est obligatoire") @PositiveOrZero(message = "Le prix doit être positif ou nul") Double price,
        String level,
        String language,
        @NotNull(message = "L'identifiant du formateur est obligatoire") Long instructorId,
        String categoryId,
        List<@Valid ModuleRequest> modules
) {
}
