package tn.esprit.evolio.enrollment.exception;

import java.time.LocalDateTime;

/**
 * Format uniforme de réponse d'erreur retourné par GlobalExceptionHandler.
 *
 * Tous les endpoints du microservice retournent ce format en cas d'erreur,
 * quelle que soit la nature de l'exception interceptée.
 *
 * path est extrait depuis HttpServletRequest.getRequestURI() dans le handler.
 */
public class ErrorResponse {

    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private String path;

    public ErrorResponse(LocalDateTime timestamp, int status, String error,
                         String message, String path) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }
}
