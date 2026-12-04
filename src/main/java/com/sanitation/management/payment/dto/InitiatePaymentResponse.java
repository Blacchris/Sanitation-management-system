package com.sanitation.management.payment.dto;

public record InitiatePaymentResponse(
        String reference,
        String authorizationUrl)
{}