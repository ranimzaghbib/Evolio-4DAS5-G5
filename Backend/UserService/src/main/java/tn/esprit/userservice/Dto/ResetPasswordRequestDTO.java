package tn.esprit.userservice.Dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "New password, with the token received by email")
public record ResetPasswordRequestDTO(

        @NotBlank(message = "The reset link is invalid")
        @Size(max = 100, message = "The reset link is invalid")
        String token,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        String password

) {
}
