package tn.esprit.userservice.Controllers;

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
import tn.esprit.userservice.Dto.RegisterRequestDTO;
import tn.esprit.userservice.Service.RegistrationService;

/** Public: lets a visitor create an account from the Evolio site. */
@RestController
@RequestMapping("/api/users/register")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Create an account (no login needed)")
    public void register(@Valid @RequestBody RegisterRequestDTO dto) {

        registrationService.register(dto);
    }
}
