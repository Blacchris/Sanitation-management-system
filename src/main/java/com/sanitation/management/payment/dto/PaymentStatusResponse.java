package com.sanitation.management.payment.dto;

import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.entity.PaymentStatus;

public record PaymentStatusResponse(
        String reference,
        PaymentInitializationStatus initializationStatus,
        PaymentStatus paymentStatus,
        String authorizationUrl,
        String failureReason) {}
