package com.sanitation.management.service_request.dto;

public record AdminResponse(
        Long id,
        String firstname,
        String lastname,
        String email
) {
}
