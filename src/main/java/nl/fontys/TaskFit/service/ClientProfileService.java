package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.exception.NotAClientException;
import nl.fontys.TaskFit.exception.UserNotFoundException;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.repository.ClientProfileRepository;
import nl.fontys.TaskFit.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ClientProfileService {

    private final UserRepository userRepository;
    private final ClientProfileRepository clientProfileRepository;

    public ClientProfileService(UserRepository userRepository,
                                ClientProfileRepository clientProfileRepository) {
        this.userRepository = userRepository;
        this.clientProfileRepository = clientProfileRepository;
    }

    @Transactional
    public SaveProfileResult saveProfile(UUID userId, ClientProfile profile) {

        // Zoek de gebruiker op.
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Alleen Client-gebruikers mogen een profiel hebben (anders 403).
        if (user.getRole() != Role.Client) {
            throw new NotAClientException("User is not a client");
        }

        // Controleer of de userId overeenkomt.
        if (!userId.equals(profile.getUserId())) {
            throw new IllegalArgumentException("Profile userId does not match");
        }

        // Eerst kijken of er al een profiel is, daarna pas opslaan.
        boolean created = !clientProfileRepository.existsById(userId);
        ClientProfile saved = clientProfileRepository.save(profile);

        // Geef het profiel en de aanmaakstatus terug aan de controller.
        return new SaveProfileResult(saved, created);
    }
}