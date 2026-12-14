package nl.fontys.TaskFit.exception;

// De ingelogde gebruiker probeert het profiel van iemand anders aan te passen (wordt 403).
public class NotProfileOwnerException extends RuntimeException {
    public NotProfileOwnerException(String message) {
        super(message);
    }
}
