package com.sanitation.management.payment.dto;


public record InitializeResponse(
        boolean status,
        String message,
        InitializeData data) {}