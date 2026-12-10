package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.model.User;

public interface TokenService {
    String generate(User user);
}
