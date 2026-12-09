package com.sanitation.management.payment.dto;


public record PaystackErrorResponse(
        Boolean status,
        String message,
        Meta meta,
        String type,
        String code,
        Boolean errorCodeMappingNotFound
) {
    public record Meta(String nextStep) {}
}
