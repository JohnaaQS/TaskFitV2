package nl.fontys.TaskFit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import nl.fontys.TaskFit.repository.ClientProfileRepository;
import nl.fontys.TaskFit.repository.FreelancerProfileRepository;
import nl.fontys.TaskFit.repository.UserRepository;

import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.exception.EmailAlreadyExistsException;
import nl.fontys.TaskFit.exception.InvalidCredentialsException;
import nl.fontys.TaskFit.model.Role;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ClientProfileRepository clientProfileRepository;

    @Mock
    private FreelancerProfileRepository freelancerProfileRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthService authService;

    // hier komen je tests

    @Test
    void register_throwsEmailAlreadyExists_whenEmailIsTaken() {
        // Arrange: het genormaliseerde adres bestaat al
        String name = "Test User";
        String email = "test@example.com";

        when(userRepository.existsByEmail(email)).thenReturn(true);

        // Act & Assert
        assertThrows(EmailAlreadyExistsException.class,
            () -> authService.register(name, email, "password", Role.Client));

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_savesNormalizedEmailAndHashedPassword() {
    // Arrange
    String name = "Test User";
    String rawEmail = " Jan@test.nl ";          // zoals de gebruiker het typt
    String password = "Welkom123";
    Role role = Role.Client;

    when(userRepository.existsByEmail("jan@test.nl")).thenReturn(false);   // schoon adres
    when(passwordEncoder.encode(password)).thenReturn("hashedPassword");
    when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    authService.register(name, rawEmail, password, role);                  // rauwe invoer

    // Assert
    ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(captor.capture());
    User user = captor.getValue();

    assertEquals(name, user.getName());
    assertEquals("jan@test.nl", user.getEmail());                          // vaste verwachte waarde
    assertEquals("hashedPassword", user.getPassword());
    assertEquals(role, user.getRole());
}

    @Test
    void register_createsClientProfile_whenRoleIsClient() {
        // Arrange: adres bestaat niet, hash en save zoals bij de vorige test, rol is Client
        String name = "Test User";
        String email = "test@example.com";
        String password = "password";
        Role role = Role.Client;

        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act: register
        authService.register(name, email, password, role);

        // Assert: clientProfileRepository.save is aangeroepen,
        //         freelancerProfileRepository.save is nooit aangeroepen
        verify(clientProfileRepository).save(any());
        verify(freelancerProfileRepository, never()).save(any());
    }

    @Test
    void login_returnsToken_whenCredentialsAreCorrect() {
        // Arrange: een User met bekend e-mail en wachtwoord
        String email = "jan@test.nl";
        String password = "Welkom123";
        User user = new User("Jan", "hashedPassword", email, Role.Client);

        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        when(passwordEncoder.matches(password, "hashedPassword")).thenReturn(true);
        when(tokenService.generate(user)).thenReturn("token123");

        // Act: login
        String token = authService.login(email, password);

        // Assert: token is zoals verwacht
        assertEquals("token123", token);
    }

    @Test
    void login_throwsInvalidCredentials_whenEmailIsUnknown() {
        // Arrange
        String email = "unknown@test.nl";
        String password = "Welkom123";

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // Act 
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> authService.login(email, password));
        
        // Assert
        assertEquals("Invalid email or password", ex.getMessage());
        verify(tokenService, never()).generate(any());
    }

    @Test
    void login_throwsInvalidCredentials_whenPasswordIsWrong() {
        // Arrange
        String email = "jan@test.nl";
        String password = "WrongPassword";
        User user = new User("Jan", "hashedPassword", email, Role.Client);

        when(userRepository.findByEmail(email)).thenReturn(java.util.Optional.of(user));
        when(passwordEncoder.matches(password, "hashedPassword")).thenReturn(false);

        //act
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> authService.login(email, password));

        //Assert
        assertEquals("Invalid email or password", ex.getMessage());
        verify(tokenService, never()).generate(any());

    }

}