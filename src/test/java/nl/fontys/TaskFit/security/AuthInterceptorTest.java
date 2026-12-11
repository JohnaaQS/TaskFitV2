package nl.fontys.TaskFit.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import nl.fontys.TaskFit.controller.AuthController;
import nl.fontys.TaskFit.controller.ClientProfileController;
import nl.fontys.TaskFit.exception.InvalidTokenException;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.service.AuthService;
import nl.fontys.TaskFit.service.ClientProfileService;
import nl.fontys.TaskFit.service.SaveProfileResult;
import nl.fontys.TaskFit.service.TokenService;

// Test de interceptor via echte requests op een beschermd en een open endpoint.
@WebMvcTest({ClientProfileController.class, AuthController.class})
class AuthInterceptorTest {

    private static final String PROFILE_BODY = """
            {"companyName":"Bouw BV","location":"Eindhoven"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private ClientProfileService clientProfileService;

    @MockitoBean
    private AuthService authService;

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/api/users/{id}/client-profile", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());

        // De controller mag niet bereikt worden.
        verify(clientProfileService, never()).saveProfile(any(), any());
    }

    @Test
    void protectedEndpoint_withoutBearerPrefix_returns401() throws Exception {
        mockMvc.perform(put("/api/users/{id}/client-profile", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "some-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401() throws Exception {
        when(tokenService.parse("bad")).thenThrow(new InvalidTokenException("Invalid or expired token"));

        mockMvc.perform(put("/api/users/{id}/client-profile", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired token"));

        verify(clientProfileService, never()).saveProfile(any(), any());
    }

    @Test
    void protectedEndpoint_withValidToken_reachesController() throws Exception {
        UUID id = UUID.randomUUID();
        when(tokenService.parse("good")).thenReturn(new AuthenticatedUser(id, Role.Client));
        when(clientProfileService.saveProfile(any(), any()))
                .thenReturn(new SaveProfileResult(new ClientProfile(id, "Bouw BV", "Eindhoven"), false));

        mockMvc.perform(put("/api/users/{id}/client-profile", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void authEndpoint_withoutToken_isNotBlocked() throws Exception {
        when(authService.register(any(), any(), any(), any()))
                .thenReturn(new User("Jan", "hash", "jan@test.nl", Role.Client));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jan","email":"jan@test.nl","password":"Geheim123!","role":"Client"}
                                """))
                .andExpect(status().isCreated());
    }
}
