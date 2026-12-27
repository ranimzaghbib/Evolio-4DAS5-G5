package tn.esprit.userservice.Service;

import org.springframework.security.oauth2.jwt.Jwt;

import tn.esprit.userservice.Dto.UserResponseDTO;

public interface CurrentUserService {

    /**
     * Returns the user linked to the token, creating it on first login.
     */
    UserResponseDTO getOrCreate(Jwt jwt);
}
