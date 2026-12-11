package nl.fontys.TaskFit.service;

import org.junit.jupiter.api.Test;
import javax.crypto.SecretKey;
import io.jsonwebtoken.security.Keys;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.exception.InvalidTokenException;
import nl.fontys.TaskFit.security.AuthenticatedUser;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;


class JwtTokenServiceTest {

    private final String secret = "thisIsATestKeyForJWTSigning1234567890";
    private final SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    private final JwtTokenService service = new JwtTokenService(secret, 3600000);

    // Hulpmethode: token terugparsen met dezelfde sleutel
    private Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
    }

    @Test
    void generate_containsUserIdAsSubject() {
        // Arrange
        User user = new User("Test", "hash", "test@example.com", Role.Client);

        // Act
        String token = service.generate(user);

        // Assert
        assertEquals(user.getId().toString(), parse(token).getSubject());
    }


    @Test
    void generate_containsRoleClaim() {
        // Arrange: een User met rol Client
        User user = new User("Test", "hash", "test@example.com", Role.Client);

        // Act: generate(user)
        String token = service.generate(user);

        // Assert: claim "role" is "Client"
        assertEquals("Client", parse(token).get("role", String.class));
    }

    @Test
    void generate_expiresAboutOneHourFromNow() {
        // Act: generate(user)
        String token = service.generate(new User("Test", "hash", "test@example.com", Role.Client));
        // Assert: expiration minus issuedAt is 3600 seconden
        assertEquals(3600000L, parse(token).getExpiration().getTime() - parse(token).getIssuedAt().getTime());
    }

    @Test
    void parse_rejectsTokenSignedWithOtherKey() {
        // Arrange: token met een andere sleutel gemaakt
        SecretKey otherKey = Keys.hmacShaKeyFor("thisIsADifferentTestKeyForJWTSigning0987654321".getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
            .subject(UUID.randomUUID().toString())
            .signWith(otherKey)
            .compact();
        // Act + Assert: parsen met jouw sleutel gooit een JwtException
        assertThrows(JwtException.class, () -> parse(token));    }

    @Test
    void parseToken_validToken_returnsUserIdAndRole() {
        // Arrange
        User user = new User("Test", "hash", "test@example.com", Role.Freelancer);
        String token = service.generate(user);

        // Act
        AuthenticatedUser result = service.parse(token);

        // Assert
        assertEquals(user.getId(), result.userId());
        assertEquals(Role.Freelancer, result.role());
    }

    @Test
    void parseToken_otherKey_throwsInvalidToken() {
        // Arrange: geldig gevormd token, maar met een andere sleutel ondertekend
        SecretKey otherKey = Keys.hmacShaKeyFor("thisIsADifferentTestKeyForJWTSigning0987654321".getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("role", "Client")
                .signWith(otherKey)
                .compact();

        // Act + Assert
        assertThrows(InvalidTokenException.class, () -> service.parse(token));
    }

    @Test
    void parseToken_expiredToken_throwsInvalidToken() {
        // Arrange: service waarvan tokens al verlopen zijn op het moment van maken
        JwtTokenService expiredService = new JwtTokenService(secret, -1000);
        String token = expiredService.generate(new User("Test", "hash", "test@example.com", Role.Client));

        // Act + Assert
        assertThrows(InvalidTokenException.class, () -> service.parse(token));
    }

    @Test
    void parseToken_garbage_throwsInvalidToken() {
        assertThrows(InvalidTokenException.class, () -> service.parse("dit-is-geen-jwt"));
    }

    @Test
    void parseToken_missingRole_throwsInvalidToken() {
        // Arrange: juiste sleutel, maar zonder rol-claim
        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .signWith(key)
                .compact();

        // Act + Assert
        assertThrows(InvalidTokenException.class, () -> service.parse(token));
    }
}