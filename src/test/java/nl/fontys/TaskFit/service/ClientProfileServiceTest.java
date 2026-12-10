package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.exception.NotAClientException;
import nl.fontys.TaskFit.exception.UserNotFoundException;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.repository.ClientProfileRepository;
import nl.fontys.TaskFit.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClientProfileRepository clientProfileRepository;

    @InjectMocks
    private ClientProfileService service;

    // Hulpmethode, zodat je de User-constructor maar op één plek hoeft aan te passen.
    private User createUser(Role role) {
        return new User("Test", "hash", "test@example.com", role);
    }

    @Test
    void saveProfile_throwsUserNotFound_whenUserDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> service.saveProfile(id, new ClientProfile(id, "Bedrijf", "Weert")));
    }

    @Test
    void saveProfile_throwsNotAClient_whenUserIsFreelancer() {
        User freelancer = createUser(Role.Freelancer);
        UUID id = freelancer.getId();
        when(userRepository.findById(id)).thenReturn(Optional.of(freelancer));

        assertThrows(NotAClientException.class,
                () -> service.saveProfile(id, new ClientProfile(id, "Bedrijf", "Weert")));

        // Er mag niets opgeslagen zijn.
        verify(clientProfileRepository, never()).save(any());
    }

    @Test
    void saveProfile_throwsIllegalArgument_whenUserIdsDoNotMatch() {
        User client = createUser(Role.Client);
        UUID id = client.getId();
        when(userRepository.findById(id)).thenReturn(Optional.of(client));

        ClientProfile profileOfSomeoneElse =
                new ClientProfile(UUID.randomUUID(), "Bedrijf", "Weert");

        assertThrows(IllegalArgumentException.class,
                () -> service.saveProfile(id, profileOfSomeoneElse));

        verify(clientProfileRepository, never()).save(any());
    }

    @Test
    void saveProfile_marksAsCreated_whenNoProfileExistsYet() {
        User client = createUser(Role.Client);
        UUID id = client.getId();
        ClientProfile profile = new ClientProfile(id, "Bedrijf", "Weert");
        when(userRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientProfileRepository.existsById(id)).thenReturn(false);
        when(clientProfileRepository.save(profile)).thenReturn(profile);

        SaveProfileResult result = service.saveProfile(id, profile);

        assertTrue(result.created());
        assertSame(profile, result.profile());
        verify(clientProfileRepository).save(profile);
    }

    @Test
    void saveProfile_marksAsUpdated_whenProfileAlreadyExists() {
        User client = createUser(Role.Client);
        UUID id = client.getId();
        ClientProfile profile = new ClientProfile(id, "Nieuw bedrijf", "Eindhoven");
        when(userRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientProfileRepository.existsById(id)).thenReturn(true);
        when(clientProfileRepository.save(profile)).thenReturn(profile);

        SaveProfileResult result = service.saveProfile(id, profile);

        assertFalse(result.created());
        verify(clientProfileRepository).save(profile);
    }
}