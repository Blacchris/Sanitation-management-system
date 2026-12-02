package com.sanitation.management.auth.service;

import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.auth.dto.*;
import com.sanitation.management.auth.entity.OtpChannel;
import com.sanitation.management.auth.entity.PendingRegistration;
import com.sanitation.management.auth.repository.PendingRegistrationRepository;
import com.sanitation.management.common.exception.*;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.security.JwtService;
import com.sanitation.management.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String REGISTRATION_MESSAGE = "A verification code will be sent shortly";
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private final CustomerRepository customerRepository;
    private final AdministratorRepository administratorRepository;
    private final PendingRegistrationRepository pendingRegistrationRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpCipher otpCipher;
    private final OtpService otpService;
    private final JwtService jwtService;


    public RegistrationResponse registerCustomer(CustomerRegistrationRequest request) {
        String email = normalizeEmail(request.getEmail());
        String phone = request.getPhoneNumber().trim();
        assertCustomerAvailable(email, phone);

        PendingRegistration pending = pendingRegistrationRepository.findByEmail(email)
                .orElseGet(PendingRegistration::new);
        assertResendAllowed(pending);

        pending.setFirstName(request.getFirstName().trim());
        pending.setLastName(request.getLastName().trim());
        pending.setEmail(email);
        pending.setPhoneNumber(phone);
        pending.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        pending.setOtpChannel(request.getOtpChannel());

        return issueOtp(pending);
    }

    @Transactional
    public RegistrationResponse resendOtp(ResendOtpRequest request) {
        String email = normalizeEmail(request.getEmail());
        PendingRegistration pending = pendingRegistrationRepository.findByEmail(email)
                .orElseThrow(InvalidOtpException::new);
        assertResendAllowed(pending);
        return issueOtp(pending);
    }

    private RegistrationResponse issueOtp(PendingRegistration pending) {
        String otp = otpService.generate();
        OtpCipher.EncryptedOtp encrypted;
        try {
            encrypted = otpCipher.encrypt(otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt OTP", e);
        }

        pending.setOtpCiphertext(encrypted.getCiphertext());
        pending.setOtpNonce(encrypted.getNonce());
        pending.setExpiresAt(Instant.now().plus(otpService.ttl()));
        pending.setAttempts(0);
        pending.resetDeliveryState();
        pendingRegistrationRepository.save(pending);

        OtpChannel channel = pending.getOtpChannel();
        String destination = channel == OtpChannel.SMS ? pending.getPhoneNumber() : pending.getEmail();

        return new RegistrationResponse(REGISTRATION_MESSAGE, pending.getEmail(), channel,
                mask(destination, channel), otpService.ttl().toSeconds());
    }

    @Transactional(noRollbackFor = {InvalidOtpException.class, TooManyAttemptsException.class})
    public AuthResponse verifyCustomerRegistration(VerifyOtpRequest request) {
        String email = normalizeEmail(request.getEmail());

        PendingRegistration pending = pendingRegistrationRepository.findByEmail(email)
                .orElseThrow(InvalidOtpException::new);

        if (pending.getAttempts() >= otpService.maxAttempts()) {
            throw new TooManyAttemptsException();
        }
        if (Instant.now().isAfter(pending.getExpiresAt())) {
            throw new InvalidOtpException();
        }
        if (!otpService.matches(request.getOtp(), decryptOtp(pending))) {
            int attempts = pending.getAttempts() + 1;
            pending.setAttempts(attempts);
            pendingRegistrationRepository.save(pending);
            throw attempts >= otpService.maxAttempts() ? new TooManyAttemptsException() : new InvalidOtpException();
        }

        assertCustomerAvailable(email, pending.getPhoneNumber());

        Customer customer = new Customer();
        customer.setFirstName(pending.getFirstName());
        customer.setLastName(pending.getLastName());
        customer.setEmail(pending.getEmail());
        customer.setPhoneNumber(pending.getPhoneNumber());
        customer.setPasswordHash(pending.getPasswordHash());
        customerRepository.save(customer);

        pendingRegistrationRepository.delete(pending);

        return AuthResponse.of(
                jwtService.generateAccessToken(customer.getId(), customer.getEmail(), Role.CUSTOMER),
                AccountSummary.from(customer));
    }




    @Transactional(readOnly = true)
    public AuthResponse loginCustomer(LoginRequest request) {
        Customer customer = customerRepository.findByEmail(normalizeEmail(request.getEmail()))
                .filter(c -> passwordEncoder.matches(request.getPassword(), c.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        return AuthResponse.of(
                jwtService.generateAccessToken(customer.getId(), customer.getEmail(), Role.CUSTOMER),
                AccountSummary.from(customer));
    }

    @Transactional(readOnly = true)
    public AuthResponse loginAdmin(LoginRequest request) {
        Administrator admin = administratorRepository.findByEmail(normalizeEmail(request.getEmail()))
                .filter(a -> passwordEncoder.matches(request.getPassword(), a.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

        if (!admin.isActive()) {
            throw new AccountNotActiveException("This account has been deactivated");
        }

        return AuthResponse.of(
                jwtService.generateAccessToken(admin.getId(), admin.getEmail(), Role.ADMIN),
                AccountSummary.from(admin));
    }


    private void assertResendAllowed(PendingRegistration pending) {
        if (pending.getOtpCiphertext() == null) {
            return;
        }
        Instant issuedAt = pending.getExpiresAt().minus(otpService.ttl());
        if (Instant.now().isBefore(issuedAt.plus(RESEND_COOLDOWN))) {
            throw new OtpAlreadySentException("A code was requested recently. Please wait a minute before trying again.");
        }
    }

    private String decryptOtp(PendingRegistration pending) {
        try {
            return otpCipher.decrypt(pending.getOtpCiphertext(), pending.getOtpNonce());
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Stored OTP could not be decrypted", e);
        }
    }

    private void assertCustomerAvailable(String email, String phone) {
        if (customerRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (customerRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException("Phone number is already registered");
        }
    }

    private static String mask(String value, OtpChannel channel) {
        if (channel == OtpChannel.SMS) {
            int keep = Math.min(3, value.length());
            return "*".repeat(value.length() - keep) + value.substring(value.length() - keep);
        }
        int at = value.indexOf('@');
        return at <= 0 ? "***" : value.charAt(0) + "***" + value.substring(at);
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}