package br.com.predictpool.auth.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import br.com.predictpool.auth.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final javax.crypto.SecretKey secretKey;
    private final long expirationMinutes;

    public JwtService(
            @Value("${jwt.secret:predictpool-auth-service-secret-key-for-jwt-2026}") String secret,
            @Value("${jwt.expiration-minutes:120}") long expirationMinutes
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String issue(User user) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMinutes * 60_000L);

        return Jwts.builder()
                .subject(user.id())
                .claim("email", user.email())
                .claim("name", user.name())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    public Claims validate(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
