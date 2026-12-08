package com.sanitation.management.security;

public record AuthenticatedAccount(
        Long id,
        Role role
) {
}