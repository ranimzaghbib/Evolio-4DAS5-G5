package com.evolio.courseservice.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.TreeMap;

// Toutes les erreurs du service sortent au format Problem Details (RFC 9457) :
// status, title, detail (le message) et, si un champ est en cause, errors { champ : message }.
// La classe parente gère déjà ResponseStatusException (404, 409...) et les erreurs de Spring.
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    // @Valid a refusé la requête : on liste tous les champs incorrects
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return handleExceptionInternal(ex, invalidFields(errors), headers, status, request);
    }

    // JSON illisible, ou valeur du mauvais type (ex. "price": "abc")
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Le JSON envoyé est absent ou illisible");
        if (ex.getCause() instanceof JsonMappingException e && !fieldPath(e).isEmpty()) {
            problem = invalidFields(Map.of(fieldPath(e), "Valeur invalide"));
        }
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Paramètre d'URL du mauvais type (ex. ?status=ABC)
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException e) {
            return handleExceptionInternal(ex, invalidFields(Map.of(e.getName(), "Valeur invalide")), headers, status, request);
        }
        return super.handleTypeMismatch(ex, headers, status, request);
    }

    // Index unique de MongoDB : deux créations du même nom au même moment
    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail handleDuplicateKey(DuplicateKeyException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Cette valeur existe déjà");
    }

    // Erreur imprévue : le détail reste dans les logs, pas dans la réponse
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erreur imprévue", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne de course-service");
    }

    private ProblemDetail invalidFields(Map<String, String> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Champs invalides : " + String.join(", ", errors.keySet()));
        problem.setProperty("errors", errors);
        return problem;
    }

    // Même écriture que @Valid : modules[0].resources[1].type
    private String fieldPath(JsonMappingException ex) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference ref : ex.getPath()) {
            if (ref.getFieldName() == null) {
                path.append('[').append(ref.getIndex()).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(ref.getFieldName());
            }
        }
        return path.toString();
    }
}
