package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.security.AuthenticatedUser;

public interface TokenService {
    String generate(User user);

    // Controleert het token en geeft terug van wie het is.
    // Gooit InvalidTokenException als het token ongeldig of verlopen is.
    AuthenticatedUser parse(String token);
}
