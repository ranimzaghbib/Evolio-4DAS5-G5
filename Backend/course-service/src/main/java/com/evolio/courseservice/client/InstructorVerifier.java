package com.evolio.courseservice.client;

import com.evolio.courseservice.exception.InvalidFieldException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

// Communication SYNCHRONE (course-service -> UserService) :
// avant d'enregistrer un cours, on vérifie que le formateur existe et que son compte est actif.
@Slf4j
@Component
@RequiredArgsConstructor
public class InstructorVerifier {

    private final UserClient userClient;

    public void verify(String instructorId) {
        UserDTO user;
        try {
            user = userClient.getUserById(instructorId);
        } catch (FeignException.NotFound e) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "instructorId", "Formateur inexistant : " + instructorId);
        } catch (FeignException.Unauthorized e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connectez-vous pour enregistrer un cours");
        } catch (FeignException.Forbidden e) {
            // UserService : chacun ne peut consulter que son propre compte (sauf ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas enregistrer un cours au nom d'un autre formateur");
        } catch (FeignException e) {
            // Service arrêté, absent d'Eureka, trop lent ou en erreur
            log.warn("UserService indisponible : {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "UserService est indisponible, réessayez plus tard");
        }
        if (user == null || !"ACTIF".equals(user.statut())) {
            throw new InvalidFieldException(HttpStatus.BAD_REQUEST, "instructorId", "Le compte du formateur n'est pas actif");
        }
    }
}
