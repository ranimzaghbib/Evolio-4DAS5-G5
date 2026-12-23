package com.evolio.community.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.UUID;

/**
 * Copie locale des champs utiles du UserResponseDTO du MS user.
 * Les champs inconnus sont ignorés ; @JsonAlias accepte plusieurs noms possibles.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDTO {
    private UUID id;

    @JsonAlias({"userName", "name", "fullName"})
    private String username;

    private String firstName;
    private String lastName;
    private String email;

    @JsonAlias({"userRole", "roleName", "type"})
    private String role;   // ex : STUDENT, TEACHER, ADMIN
}
