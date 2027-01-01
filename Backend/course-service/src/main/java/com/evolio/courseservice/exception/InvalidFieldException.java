package com.evolio.courseservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

// Erreur causée par un champ précis : la réponse contient "errors": { "champ": "message" }
public class InvalidFieldException extends ResponseStatusException {

    public InvalidFieldException(HttpStatus status, String field, String message) {
        super(status, message);
        getBody().setProperty("errors", Map.of(field, message));
    }
}
