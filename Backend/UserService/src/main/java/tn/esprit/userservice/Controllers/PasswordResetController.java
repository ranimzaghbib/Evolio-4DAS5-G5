package tn.esprit.userservice.Controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.userservice.Dto.ForgotPasswordRequestDTO;
import tn.esprit.userservice.Dto.ResetPasswordRequestDTO;
import tn.esprit.userservice.Service.PasswordResetService;

/** Public : "mot de passe oublié", sans être connecté. */
@RestController
@RequestMapping("/api/users/password")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @SecurityRequirements
    @Operation(summary = "Send a reset link by email (same answer whether the account exists or not)")
    public void forgot(@Valid @RequestBody ForgotPasswordRequestDTO dto) {

        passwordResetService.requestReset(dto.email());
    }

    @PostMapping("/check")
    @SecurityRequirements
    @Operation(summary = "Tell whether a reset link can still be used")
    public Map<String, Boolean> check(@RequestBody Map<String, String> body) {

        return Map.of("valid", passwordResetService.isValid(body.get("token")));
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements
    @Operation(summary = "Choose a new password with the link received by email")
    public void reset(@Valid @RequestBody ResetPasswordRequestDTO dto) {

        passwordResetService.resetPassword(dto.token(), dto.password());
    }
}
