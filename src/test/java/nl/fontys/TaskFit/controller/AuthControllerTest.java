package nl.fontys.TaskFit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.service.AuthService;
import nl.fontys.TaskFit.service.TokenService;

// Laadt alleen de web-laag (controller + GlobalExceptionHandler), de service is een mock.
@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    // Nodig omdat de AuthInterceptor (web-laag) een TokenService vraagt.
    @MockitoBean
    private TokenService tokenService;

    @Test
    void register_validRequest_returns201() throws Exception {
        when(authService.register(any(), any(), any(), any()))
                .thenReturn(new User("Jan", "hash", "jan@test.nl", Role.Client));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jan","email":"jan@test.nl","password":"Geheim123!","role":"Client"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jan@test.nl"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void register_weakPassword_returns400WithFieldName() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jan","email":"jan@test.nl","password":"a","role":"Client"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid field(s): password"))
                .andExpect(jsonPath("$.errors.password").exists());

        // Bij foute invoer mag de service niet aangeroepen worden.
        verify(authService, never()).register(any(), any(), any(), any());
    }

    @Test
    void register_invalidEmailAndEmptyName_returns400NamingBothFields() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"geen-email","password":"Geheim123!","role":"Client"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }
}
