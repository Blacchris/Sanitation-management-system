package com.sanitation.management.payment.dto;


import com.fasterxml.jackson.annotation.JsonProperty;

public record InitializeData(
        @JsonProperty("authorization_url") String authorizationUrl) {}