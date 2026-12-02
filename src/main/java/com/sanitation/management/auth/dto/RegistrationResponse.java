package com.sanitation.management.auth.dto;

import com.sanitation.management.auth.entity.OtpChannel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class RegistrationResponse {

    private final String message;
    private final String email;
    private final OtpChannel channel;
    private final String sentTo;
    private final long otpExpiresInSeconds;
}
