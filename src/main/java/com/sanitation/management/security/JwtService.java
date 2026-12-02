package com.sanitation.management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLE = "role";

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = buildKey(properties.getSecret());
    }

    public AccessToken generateAccessToken(Long id, String email, Role role) {
        Date issuedAt = new Date();
        Date expiresAt = new Date(issuedAt.getTime() + properties.getAccessTokenTtl().toMillis());

        String token = Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(id))
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLE, role.name())
                .signWith(key)
                .compact();

        return new AccessToken(token, properties.getAccessTokenTtl().toSeconds());
    }


    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private static SecretKey buildKey(String base64Secret) {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(base64Secret);
        } catch (RuntimeException ex) {
            throw new IllegalStateException("app.jwt.secret (JWT_SECRET) must be Base64-encoded", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret (JWT_SECRET) must decode to at least 32 bytes (256 bits) for HS256");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
