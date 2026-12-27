package tn.esprit.userservice.Service;

import tn.esprit.userservice.Dto.RegisterRequestDTO;

public interface RegistrationService {

    /** Creates the account in Keycloak. The user is added to the database at the first login. */
    void register(RegisterRequestDTO dto);
}
