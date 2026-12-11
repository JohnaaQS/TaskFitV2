package nl.fontys.TaskFit.security;

import java.util.UUID;

import nl.fontys.TaskFit.model.Role;

// Wie de request doet, zoals het uit een geldig token is gehaald.
public record AuthenticatedUser(UUID userId, Role role) {
}
