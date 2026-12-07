package com.sanitation.management.auth.dto;

import com.sanitation.management.security.AccessToken;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponse {

    private final String tokenType;
    private final String accessToken;
    private final long expiresIn;
    private final AccountSummary user;

    public static AuthResponse of(AccessToken token, AccountSummary account) {
        return new AuthResponse("Bearer", token.getToken(), token.getExpiresInSeconds(), account);
    }

    @Override
    public String toString() {
        return "AuthResponse{tokenType=" + tokenType + ", accessToken=****, expiresIn=" + expiresIn
                + ", user=" + user + "}";
    }
}
