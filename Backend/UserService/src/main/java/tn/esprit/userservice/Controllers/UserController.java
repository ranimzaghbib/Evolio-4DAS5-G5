
package tn.esprit.userservice.Controllers;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.userservice.Dto.UserRequestDTO;
import tn.esprit.userservice.Dto.UserResponseDTO;
import tn.esprit.userservice.Service.CurrentUserService;
import tn.esprit.userservice.Service.UserService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO createUser(
            @Valid @RequestBody UserRequestDTO dto) {

        return userService.createUser(dto);
    }

    // Utilisateur connecté : créé dans la base à la première connexion
    @GetMapping("/me")
    public UserResponseDTO getCurrentUser(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {

        return currentUserService.getOrCreate(jwt);
    }

    @PreAuthorize("@access.isUser(#id)")
    @GetMapping("/{id}")
    public UserResponseDTO getUserById(@PathVariable UUID id) {

        return userService.getUserById(id);
    }

    @GetMapping("/email/{email}")
    public UserResponseDTO getUserByEmail(@PathVariable String email) {

        return userService.getUserByEmail(email);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponseDTO> getAllUsers() {

        return userService.getAllUsers();
    }

    @PreAuthorize("@access.isUser(#id)")
    @PutMapping("/{id}")
    public UserResponseDTO updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UserRequestDTO dto) {

        return userService.updateUser(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(@PathVariable UUID id) {

        userService.deleteUser(id);
    }
}
