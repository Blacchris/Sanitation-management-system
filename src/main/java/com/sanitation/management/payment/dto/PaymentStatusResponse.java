package com.sanitation.management.payment.dto;

import com.sanitation.management.payment.entity.PaymentInitializationStatus;

public record PaymentStatusResponse(
        String reference,
        PaymentInitializationStatus initializationStatus,
        String authorizationUrl,
        String failureReason) {}