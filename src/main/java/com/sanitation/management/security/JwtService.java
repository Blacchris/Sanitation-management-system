package com.sanitation.management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Date;

@Service
public class JwtService {

    public static final String CLAIM_ROLE = "role";

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = buildKey(properties.getSecret());
    }

    public AccessToken generateAccessToken(Long id, Role role) {
        Date issuedAt = new Date();
        Date expiresAt = new Date(issuedAt.getTime() + properties.getAccessTokenTtl().toMillis());

        String token = Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(role.name() + ":" + id)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .claim(CLAIM_ROLE, role.name())
                .signWith(key, Jwts.SIG.HS256)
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

    private static SecretKey buildKey(String secret) {

        byte[] bytes;

        System.out.println("JWT secret length: " + secret.length());
        System.out.println("Contains underscore (_): " + secret.contains("_"));
        System.out.println("Contains hyphen (-): " + secret.contains("-"));
        System.out.println("Has leading/trailing whitespace: "
                + !secret.equals(secret.trim()));
        System.out.println("Has base64: prefix: " + secret.startsWith("base64:"));

        try {
            bytes = Decoders.BASE64.decode(secret);
        } catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "JWT secret must be Base64-encoded",
                    ex
            );
        }

        if (bytes.length != 32) {
            throw new IllegalStateException(
                    "JWT secret must decode to exactly 32 bytes for HS256"
            );
        }

        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
