package nl.fontys.TaskFit.service;

import nl.fontys.TaskFit.exception.NotAClientException;
import nl.fontys.TaskFit.exception.NotProfileOwnerException;
import nl.fontys.TaskFit.exception.UserNotFoundException;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.repository.ClientProfileRepository;
import nl.fontys.TaskFit.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void saveProfile_throwsNotProfileOwner_whenCallerIsSomeoneElse() {
        UUID otherUserId = UUID.randomUUID();
        UUID callerId = UUID.randomUUID();

        assertThrows(NotProfileOwnerException.class,
                () -> service.saveProfile(callerId, otherUserId, "Bedrijf", "Weert"));

        // Niet opgezocht en niets opgeslagen.
        verify(userRepository, never()).findById(any());
        verify(clientProfileRepository, never()).save(any());
    }

    @Test
    void saveProfile_throwsUserNotFound_whenUserDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> service.saveProfile(id, id, "Bedrijf", "Weert"));
    }

    @Test
    void saveProfile_throwsNotAClient_whenUserIsFreelancer() {
        User freelancer = createUser(Role.Freelancer);
        UUID id = freelancer.getId();
        when(userRepository.findById(id)).thenReturn(Optional.of(freelancer));

        NotAClientException ex = assertThrows(NotAClientException.class,
                () -> service.saveProfile(id, id, "Bedrijf", "Weert"));

        // Melding zoals in de acceptatiecriteria van US1.3.
        assertEquals("Only clients can add company details", ex.getMessage());

        // Er mag niets opgeslagen zijn.
        verify(clientProfileRepository, never()).save(any());
    }

    @Test
    void saveProfile_savesCompanyDetails_forOwnClientProfile() {
        User client = createUser(Role.Client);
        UUID id = client.getId();
        when(userRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ClientProfile result = service.saveProfile(id, id, "Bouw BV", "Eindhoven");

        // Controleer wat er echt naar de database gaat.
        ArgumentCaptor<ClientProfile> captor = ArgumentCaptor.forClass(ClientProfile.class);
        verify(clientProfileRepository).save(captor.capture());
        ClientProfile saved = captor.getValue();
        assertEquals(id, saved.getUserId());
        assertEquals("Bouw BV", saved.getCompanyName());
        assertEquals("Eindhoven", saved.getLocation());
        assertSame(saved, result);
    }
}
