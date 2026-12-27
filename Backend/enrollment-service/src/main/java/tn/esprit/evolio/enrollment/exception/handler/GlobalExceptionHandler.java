package tn.esprit.evolio.enrollment.exception.handler;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.esprit.evolio.enrollment.exception.CouponAlreadyUsedException;
import tn.esprit.evolio.enrollment.exception.CouponExhaustedException;
import tn.esprit.evolio.enrollment.exception.CouponExpiredException;
import tn.esprit.evolio.enrollment.exception.CouponInactiveException;
import tn.esprit.evolio.enrollment.exception.CouponNotApplicableException;
import tn.esprit.evolio.enrollment.exception.CouponNotFoundException;
import tn.esprit.evolio.enrollment.exception.CourseNotFoundException;
import tn.esprit.evolio.enrollment.exception.EnrollmentAlreadyActiveException;
import tn.esprit.evolio.enrollment.exception.EnrollmentNotFoundException;
import tn.esprit.evolio.enrollment.exception.ErrorResponse;
import tn.esprit.evolio.enrollment.exception.InvalidEnrollmentStatusException;
import tn.esprit.evolio.enrollment.exception.PaymentFailedException;
import tn.esprit.evolio.enrollment.exception.PaymentNotFoundException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * Gestionnaire centralisé des exceptions pour enrollment-service.
 *
 * Intercepte toutes les exceptions levées par les controllers et les traduit
 * en réponses HTTP avec le format uniforme ErrorResponse.
 *
 * Aucun détail interne (stack trace, message système) n'est exposé au client
 * pour les erreurs HTTP 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // -------------------------------------------------------------------------
    // HTTP 404 — Not Found
    // -------------------------------------------------------------------------

    @ExceptionHandler(EnrollmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEnrollmentNotFound(
            EnrollmentNotFoundException ex,
            HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(CourseNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCourseNotFound(
            CourseNotFoundException ex,
            HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(CouponNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCouponNotFound(
            CouponNotFoundException ex,
            HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePaymentNotFound(
            PaymentNotFoundException ex,
            HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // HTTP 409 — Conflict
    // -------------------------------------------------------------------------

    @ExceptionHandler(EnrollmentAlreadyActiveException.class)
    public ResponseEntity<ErrorResponse> handleEnrollmentAlreadyActive(
            EnrollmentAlreadyActiveException ex,
            HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidEnrollmentStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEnrollmentStatus(
            InvalidEnrollmentStatusException ex,
            HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // HTTP 400 — Bad Request (coupons)
    // -------------------------------------------------------------------------

    @ExceptionHandler(CouponExpiredException.class)
    public ResponseEntity<ErrorResponse> handleCouponExpired(
            CouponExpiredException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(CouponExhaustedException.class)
    public ResponseEntity<ErrorResponse> handleCouponExhausted(
            CouponExhaustedException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(CouponAlreadyUsedException.class)
    public ResponseEntity<ErrorResponse> handleCouponAlreadyUsed(
            CouponAlreadyUsedException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(CouponInactiveException.class)
    public ResponseEntity<ErrorResponse> handleCouponInactive(
            CouponInactiveException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(CouponNotApplicableException.class)
    public ResponseEntity<ErrorResponse> handleCouponNotApplicable(
            CouponNotApplicableException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // HTTP 400 — Bad Request (validation Bean Validation)
    // -------------------------------------------------------------------------

    /**
     * Intercepte les erreurs de validation des DTO annotés @Valid.
     * Collecte tous les messages de champs invalides en une seule chaîne lisible.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return build(HttpStatus.BAD_REQUEST, message, request);
    }

    // -------------------------------------------------------------------------
    // HTTP 400 — Bad Request (JSON invalide)
    // -------------------------------------------------------------------------

    /**
     * Intercepte les requêtes dont le corps JSON est mal formé ou illisible.
     * Retourne un message générique sans exposer les détails du parsing.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Le corps de la requête est absent ou contient un JSON invalide", request);
    }

    // -------------------------------------------------------------------------
    // HTTP 402 — Payment Required
    // -------------------------------------------------------------------------

    /**
     * Intercepte l'échec de simulation de paiement.
     * Payment FAILED est déjà persisté en base avant que cette exception soit levée.
     * Aucun rollback ne peut affecter cet enregistrement (transaction indépendante).
     */
    @ExceptionHandler(PaymentFailedException.class)
    public ResponseEntity<ErrorResponse> handlePaymentFailed(
            PaymentFailedException ex,
            HttpServletRequest request) {
        return build(HttpStatus.PAYMENT_REQUIRED, ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // HTTP 400 — Bad Request (paramètres de requête invalides)
    // -------------------------------------------------------------------------

    /**
     * Intercepte les requêtes dont un paramètre de requête obligatoire est absent
     * (ex. GET /api/payments sans learnerId).
     * Sans ce handler, l'exception remontait au filet de sécurité générique
     * et produisait un HTTP 500 trompeur au lieu d'un 400.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Paramètre obligatoire manquant : " + ex.getParameterName(), request);
    }

    /**
     * Intercepte les paramètres de requête ou variables de chemin mal typés
     * (ex. learnerId ou {id} qui n'est pas un UUID valide).
     * Retourne un 400 explicite plutôt qu'un 500.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Valeur invalide pour le paramètre : " + ex.getName(), request);
    }

    // -------------------------------------------------------------------------
    // HTTP 500 — Internal Server Error (filet de sécurité)
    // -------------------------------------------------------------------------

    /**
     * Intercepte toute exception non gérée explicitement.
     * Journalise le détail complet côté serveur.
     * Ne retourne aucun détail interne au client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        log.error("Erreur interne non gérée sur {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur interne est survenue", request);
    }

    // -------------------------------------------------------------------------
    // Méthode utilitaire
    // -------------------------------------------------------------------------

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message,
                                                 HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }
}
