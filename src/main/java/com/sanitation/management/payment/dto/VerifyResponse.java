package com.sanitation.management.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** GET /transaction/verify/:reference. The "data" block has the same shape as a webhook's charge event. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VerifyResponse(
        boolean status,
        String message,
        WebhookData data) {}
