package nl.fontys.TaskFit.exception;

// Token ontbreekt, is ongeldig of is verlopen (wordt 401).
public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException(String message) {
        super(message);
    }
}
