package com.sanitation.management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Service;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    @NullMarked
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader == null ||
                !authorizationHeader.regionMatches(
                        true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length()
                )) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader
                .substring(BEARER_PREFIX.length())
                .trim();

        AuthenticatedAccount account;

        try {
            if (token.isBlank()) {
                throw new IllegalArgumentException("Empty bearer token");
            }

            Claims claims = jwtService.parseToken(token);

            account = extractAccount(claims);

        } catch (JwtException | IllegalArgumentException ex) {

            SecurityContextHolder.clearContext();

            writeUnauthorizedResponse(response);
            return;
        }

        SimpleGrantedAuthority authority =
                new SimpleGrantedAuthority(
                        "ROLE_" + account.role().name()
                );

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        account,
                        null,
                        List.of(authority)
                );

        authentication.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        filterChain.doFilter(request, response);
    }

    private AuthenticatedAccount extractAccount(Claims claims) {

        String subject = claims.getSubject();

        String roleClaim = claims.get(
                JwtService.CLAIM_ROLE,
                String.class
        );

        if (subject == null || roleClaim == null ||
                claims.getExpiration() == null) {

            throw new IllegalArgumentException(
                    "Required JWT claims are missing"
            );
        }

        String[] subjectParts = subject.split(":", 2);

        if (subjectParts.length != 2) {
            throw new IllegalArgumentException("Invalid JWT subject");
        }

        Role subjectRole = Role.valueOf(subjectParts[0]);

        Role claimRole = Role.valueOf(roleClaim);

        if (subjectRole != claimRole) {
            throw new IllegalArgumentException(
                    "JWT role mismatch"
            );
        }

        Long accountId = Long.parseLong(subjectParts[1]);

        if (accountId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid account ID"
            );
        }

        return new AuthenticatedAccount(accountId, claimRole);
    }

    private void writeUnauthorizedResponse(
            HttpServletResponse response
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                "Bearer error=\"invalid_token\""
        );

        response.getWriter().write("""
                {
                    "status": 401,
                    "error": "Unauthorized",
                    "message": "Invalid or expired access token"
                }
                """);
    }
}
