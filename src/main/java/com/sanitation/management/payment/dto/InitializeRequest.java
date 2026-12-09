package com.sanitation.management.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record InitializeRequest(
        String email,
        long amount,
        String reference,
        String currency,
        @JsonProperty("callback_url") String callbackUrl) {}