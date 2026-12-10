package com.sanitation.management.customer.dto;

/** Tells the app where the code went (masked) and how long it stays valid. */
public record ContactChangeResponse(String message, String sentTo, long expiresInSeconds) {
}
