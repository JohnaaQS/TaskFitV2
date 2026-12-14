package nl.fontys.TaskFit.controller;

import nl.fontys.TaskFit.dto.ClientProfileRequest;
import nl.fontys.TaskFit.dto.ClientProfileResponse;
import nl.fontys.TaskFit.model.ClientProfile;
import nl.fontys.TaskFit.security.AuthInterceptor;
import nl.fontys.TaskFit.security.AuthenticatedUser;
import nl.fontys.TaskFit.service.ClientProfileService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class ClientProfileController {

    private final ClientProfileService service;

    // Constructor injection om de servicelogica te hergebruiken.
    public ClientProfileController(ClientProfileService service) {
        this.service = service;
    }

    @PutMapping("/{id}/client-profile")
    public ResponseEntity<ClientProfileResponse> saveProfile(
            @PathVariable UUID id,
            @RequestBody ClientProfileRequest request,
            // Door de AuthInterceptor uit het token gehaald.
            @RequestAttribute(AuthInterceptor.AUTHENTICATED_USER) AuthenticatedUser caller) {

        // De service controleert eigenaar en rol, en slaat daarna op.
        ClientProfile saved = service.saveProfile(
                caller.userId(),
                id,
                request.companyName(),
                request.location());

        // Altijd 200: het (lege) profiel bestaat al sinds de registratie.
        return ResponseEntity.ok(new ClientProfileResponse(
                saved.getUserId(),
                saved.getCompanyName(),
                saved.getLocation(),
                "Your company details have been saved"));
    }
}
