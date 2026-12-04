package com.sanitation.management.service_request.dto;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber

) {
}
