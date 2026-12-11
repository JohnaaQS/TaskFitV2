package nl.fontys.TaskFit.security;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import nl.fontys.TaskFit.exception.InvalidTokenException;
import nl.fontys.TaskFit.service.TokenService;

// Draait vóór elke beschermde controller-methode en controleert het JWT.
@Component
public class AuthInterceptor implements HandlerInterceptor {

    // Onder deze naam kan een controller de ingelogde gebruiker ophalen (@RequestAttribute).
    public static final String AUTHENTICATED_USER = "authenticatedUser";

    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokenService;

    public AuthInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {

        // CORS-preflight van de browser heeft nooit een token; die laten we door.
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }

        // Verwacht: "Authorization: Bearer <token>".
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new InvalidTokenException("Missing or invalid Authorization header");
        }

        String token = header.substring(BEARER_PREFIX.length());

        // Gooit InvalidTokenException bij een fout token; GlobalExceptionHandler maakt er 401 van.
        AuthenticatedUser user = tokenService.parse(token);

        // Bewaar wie er ingelogd is, zodat de controller dat kan gebruiken.
        request.setAttribute(AUTHENTICATED_USER, user);
        return true;
    }
}
