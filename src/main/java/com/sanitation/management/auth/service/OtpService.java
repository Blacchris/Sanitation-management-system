package com.sanitation.management.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;

@Component
public class OtpService {

    private static final int OTP_BOUND = 1_000_000;

    private final Duration ttl;
    private final int maxAttempts;
    private final SecureRandom random = new SecureRandom();

    public OtpService(@Value("${otp.ttl-minutes:10}") long ttlMinutes,
                      @Value("${otp.max-attempts:5}") int maxAttempts) {
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.maxAttempts = maxAttempts;
    }

    public Duration ttl() {
        return ttl;
    }

    public int maxAttempts() {
        return maxAttempts;
    }

    public String generate() {
        return String.format("%06d", random.nextInt(OTP_BOUND));
    }

    public boolean matches(String submitted, String expected) {
        return MessageDigest.isEqual(
                submitted.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }
}
