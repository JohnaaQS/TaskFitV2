package nl.fontys.TaskFit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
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

import nl.fontys.TaskFit.exception.NotAClientException;
import nl.fontys.TaskFit.exception.NotProfileOwnerException;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.security.AuthenticatedUser;
import nl.fontys.TaskFit.service.ClientProfileService;
import nl.fontys.TaskFit.service.TokenService;

@WebMvcTest(ClientProfileController.class)
class ClientProfileControllerTest {

    private static final String BODY = """
            {"companyName":"Bouw BV","location":"Eindhoven"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClientProfileService service;

    @MockitoBean
    private TokenService tokenService;

    @Test
    void saveProfile_ownProfile_returns200WithConfirmation() throws Exception {
        UUID id = UUID.randomUUID();
        when(tokenService.parse("token")).thenReturn(new AuthenticatedUser(id, Role.Client));
        // De ingelogde user (uit het token) moet als callerId doorgegeven worden.
        when(service.saveProfile(eq(id), eq(id), eq("Bouw BV"), eq("Eindhoven")))
                .thenReturn(new ClientProfile(id, "Bouw BV", "Eindhoven"));

        mockMvc.perform(put("/api/users/{id}/client-profile", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Bouw BV"))
                .andExpect(jsonPath("$.location").value("Eindhoven"))
                .andExpect(jsonPath("$.message").value("Your company details have been saved"));
    }

    @Test
    void saveProfile_someoneElsesProfile_returns403() throws Exception {
        UUID callerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        when(tokenService.parse("token")).thenReturn(new AuthenticatedUser(callerId, Role.Client));
        when(service.saveProfile(eq(callerId), eq(otherId), any(), any()))
                .thenThrow(new NotProfileOwnerException("You can only change your own company details"));

        mockMvc.perform(put("/api/users/{id}/client-profile", otherId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only change your own company details"));
    }

    @Test
    void saveProfile_freelancer_returns403WithMessage() throws Exception {
        UUID id = UUID.randomUUID();
        when(tokenService.parse("token")).thenReturn(new AuthenticatedUser(id, Role.Freelancer));
        when(service.saveProfile(eq(id), eq(id), any(), any()))
                .thenThrow(new NotAClientException("Only clients can add company details"));

        mockMvc.perform(put("/api/users/{id}/client-profile", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only clients can add company details"));
    }
}
