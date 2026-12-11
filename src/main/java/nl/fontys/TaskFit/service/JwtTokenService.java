package nl.fontys.TaskFit.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import nl.fontys.TaskFit.exception.InvalidTokenException;
import nl.fontys.TaskFit.model.Role;
import nl.fontys.TaskFit.model.User;
import nl.fontys.TaskFit.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtTokenService implements TokenService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtTokenService(@Value("${jwt.secret}") String secret,
                           @Value("${jwt.expiration-ms}") long expirationMs) {
        // Een te korte sleutel (< 32 bytes) geeft hier direct een fout bij het opstarten.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    @Override
    public String generate(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(key)
                .compact();
    }

    @Override
    public AuthenticatedUser parse(String token) {
        try {
            // verifyWith controleert de handtekening, parseSignedClaims ook de vervaldatum.
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            Role role = Role.valueOf(claims.get("role", String.class));
            return new AuthenticatedUser(userId, role);
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            // JwtException: handtekening fout, verlopen of geen geldig JWT.
            // IllegalArgumentException/NullPointerException: subject of rol ontbreekt of is onzin.
            throw new InvalidTokenException("Invalid or expired token");
        }
    }
}