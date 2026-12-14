package nl.fontys.TaskFit.dto;

import java.util.UUID;

public record ClientProfileResponse(
    UUID userId,
    String companyName,
    String location,
    // Bevestiging voor de gebruiker (US1.3).
    String message
) {
}
