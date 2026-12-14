package nl.fontys.TaskFit.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Geeft 404 als de gebruiker niet bestaat.
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleUserNotFound(
            UserNotFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 403 als de gebruiker geen client is.
    @ExceptionHandler(NotAClientException.class)
    public ResponseEntity<Map<String, String>> handleNotAClient(
            NotAClientException ex) {

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 403 als iemand het profiel van een ander probeert aan te passen.
    @ExceptionHandler(NotProfileOwnerException.class)
    public ResponseEntity<Map<String, String>> handleNotProfileOwner(
            NotProfileOwnerException ex) {

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 409 als het e-mailadres al bestaat.
    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleEmailAlreadyExists(
            EmailAlreadyExistsException ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 401 als de inloggegevens ongeldig zijn.
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials(
            InvalidCredentialsException ex) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 401 als het token ontbreekt, ongeldig is of verlopen is.
    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<Map<String, String>> handleInvalidToken(
            InvalidTokenException ex) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", ex.getMessage()));
    }

    // Geeft 400 als een veld in de request niet aan de validatieregels voldoet (@Valid).
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex) {

        // Per veld de eerste foutmelding; LinkedHashMap houdt de volgorde vast.
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }

        // De melding noemt de foute velden, zodat de gebruiker weet wat er mis is.
        String message = "Invalid field(s): " + String.join(", ", errors.keySet());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", message, "errors", errors));
    }

}