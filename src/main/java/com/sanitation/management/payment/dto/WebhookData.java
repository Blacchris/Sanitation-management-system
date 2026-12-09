package com.sanitation.management.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WebhookData(
        Long id,
        String status,
        String reference,
        long amount,
        String currency,
        String channel,
        @JsonProperty("gateway_response") String gatewayResponse,
        @JsonProperty("paid_at") OffsetDateTime paidAt) {}