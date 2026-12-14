package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.exception.NotAClientException;
import nl.fontys.TaskFit.exception.NotProfileOwnerException;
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

    // callerId = wie er ingelogd is (uit het token), userId = wiens profiel uit de URL.
    @Transactional
    public ClientProfile saveProfile(UUID callerId, UUID userId,
                                     String companyName, String location) {

        // Je mag alleen je eigen bedrijfsgegevens aanpassen (anders 403).
        // Dit staat vóór de zoekactie, zodat niet te zien is welke ids bestaan.
        if (!callerId.equals(userId)) {
            throw new NotProfileOwnerException("You can only change your own company details");
        }

        // Zoek de gebruiker op.
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        // Alleen Client-gebruikers mogen bedrijfsgegevens hebben (anders 403).
        if (user.getRole() != Role.Client) {
            throw new NotAClientException("Only clients can add company details");
        }

        // Het profiel bestaat al sinds de registratie; save() werkt het bij.
        return clientProfileRepository.save(new ClientProfile(userId, companyName, location));
    }
}
