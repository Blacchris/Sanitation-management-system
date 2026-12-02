package com.sanitation.management.security;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
public class AccessToken {

    private final String value;
    private final long expiresInSeconds;
}
