package com.sanitation.management.customer.service;

import com.sanitation.management.auth.service.BrevoClient;
import com.sanitation.management.auth.service.OtpCipher;
import com.sanitation.management.auth.service.OtpService;
import com.sanitation.management.common.exception.CustomerNotFoundException;
import com.sanitation.management.common.exception.DuplicateResourceException;
import com.sanitation.management.common.exception.IncorrectPasswordException;
import com.sanitation.management.common.exception.InvalidContactChangeException;
import com.sanitation.management.common.exception.InvalidOtpException;
import com.sanitation.management.common.exception.OtpAlreadySentException;
import com.sanitation.management.customer.dto.ContactChangeResponse;
import com.sanitation.management.customer.dto.CustomerProfileResponse;
import com.sanitation.management.customer.entity.ContactType;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.entity.PendingContactChange;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.customer.repository.PendingContactChangeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/**
 * Customer profile updates. Names change immediately. Email and phone changes are two steps:
 * a code is sent to the NEW address/number, and only the right code makes the switch. The old value stays active until then.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerProfileService {

    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private final CustomerRepository customerRepository;
    private final PendingContactChangeRepository pendingRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpCipher otpCipher;
    private final OtpService otpService;
    private final BrevoClient brevo;

    @Transactional(readOnly = true)
    public CustomerProfileResponse get(Long customerId) {
        return CustomerProfileResponse.from(findCustomer(customerId));
    }

    @Transactional
    public CustomerProfileResponse updateName(Long customerId, String firstName, String lastName) {
        var customer = findCustomer(customerId);
        customer.setFirstName(firstName.trim());
        customer.setLastName(lastName.trim());
        return CustomerProfileResponse.from(customer);
    }

    @Transactional
    public ContactChangeResponse startEmailChange(Long customerId, String newEmail, String password) {
        var customer = findCustomer(customerId);
        requirePassword(customer, password);

        var email = newEmail.trim().toLowerCase(Locale.ROOT);
        if (email.equals(customer.getEmail())) {
            throw new InvalidContactChangeException("That is already your email address");
        }
        if (customerRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        return issue(customer, ContactType.EMAIL, email);
    }

    @Transactional
    public ContactChangeResponse startPhoneChange(Long customerId, String newPhone, String password) {
        var customer = findCustomer(customerId);
        requirePassword(customer, password);

        var phone = newPhone.trim();
        if (phone.equals(customer.getPhoneNumber())) {
            throw new InvalidContactChangeException("That is already your phone number");
        }
        if (customerRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException("Phone number is already registered");
        }
        return issue(customer, ContactType.PHONE, phone);
    }

    @Transactional
    public ContactChangeResponse resend(Long customerId, ContactType type) {
        var pending = pendingRepository.findByCustomer_IdAndContactType(customerId, type)
                .orElseThrow(() -> new InvalidContactChangeException("There is no pending change to verify. Start the change again."));
        return issue(pending.getCustomer(), type, pending.getNewValue());
    }

    // Wrong codes still have to be counted, so those exceptions must not roll the attempt back.
    @Transactional(noRollbackFor = {InvalidOtpException.class, InvalidContactChangeException.class})
    public CustomerProfileResponse verify(Long customerId, ContactType type, String otp) {

        var pending = pendingRepository.findByCustomer_IdAndContactType(customerId, type)
                .orElseThrow(InvalidOtpException::new);

        if (pending.getAttempts() >= otpService.maxAttempts()) {
            throw new InvalidContactChangeException("Too many incorrect attempts. Start the change again to get a new code.");
        }
        if (Instant.now().isAfter(pending.getExpiresAt())) {
            throw new InvalidOtpException();
        }
        if (!otpService.matches(otp, decrypt(pending))) {
            pending.setAttempts(pending.getAttempts() + 1);
            pendingRepository.save(pending);
            throw new InvalidOtpException();
        }

        var customer = findCustomer(customerId);
        var previousEmail = customer.getEmail();

        // Re-check: someone else may have taken it while the code was in flight.
        if (type == ContactType.EMAIL) {
            if (customerRepository.existsByEmail(pending.getNewValue())) {
                throw new DuplicateResourceException("Email is already registered");
            }
            customer.setEmail(pending.getNewValue());
            notifyAfterCommit(previousEmail, "Your email address was changed",
                    "The email address on your Sanitation account was changed to " + mask(pending.getNewValue(), ContactType.EMAIL)
                            + ". If this wasn't you, please contact support right away.");
        } else {
            if (customerRepository.existsByPhoneNumber(pending.getNewValue())) {
                throw new DuplicateResourceException("Phone number is already registered");
            }
            customer.setPhoneNumber(pending.getNewValue());
            notifyAfterCommit(customer.getEmail(), "Your phone number was changed",
                    "The phone number on your Sanitation account was changed to " + mask(pending.getNewValue(), ContactType.PHONE)
                            + ". If this wasn't you, please contact support right away.");
        }

        pendingRepository.delete(pending);
        return CustomerProfileResponse.from(customer);
    }

    // ---------- helpers ----------

    private ContactChangeResponse issue(Customer customer, ContactType type, String newValue) {
        var pending = pendingRepository.findByCustomer_IdAndContactType(customer.getId(), type)
                .orElseGet(PendingContactChange::new);
        assertCooldown(pending);

        OtpCipher.EncryptedOtp encrypted;
        try {
            encrypted = otpCipher.encrypt(otpService.generate());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt OTP", e);
        }

        pending.setCustomer(customer);
        pending.setContactType(type);
        pending.setNewValue(newValue);
        pending.setOtpCiphertext(encrypted.getCiphertext());
        pending.setOtpNonce(encrypted.getNonce());
        pending.setExpiresAt(Instant.now().plus(otpService.ttl()));
        pending.setAttempts(0);
        pending.resetDeliveryState(); // the delivery worker picks it up and sends the code
        pendingRepository.save(pending);

        return new ContactChangeResponse("A verification code will be sent shortly", mask(newValue, type), otpService.ttl().toSeconds());
    }

    private void assertCooldown(PendingContactChange pending) {
        if (pending.getOtpCiphertext() == null) {
            return;
        }
        Instant issuedAt = pending.getExpiresAt().minus(otpService.ttl());
        if (Instant.now().isBefore(issuedAt.plus(RESEND_COOLDOWN))) {
            throw new OtpAlreadySentException("A code was requested recently. Please wait a minute before trying again.");
        }
    }

    private void requirePassword(Customer customer, String password) {
        if (!passwordEncoder.matches(password, customer.getPasswordHash())) {
            throw new IncorrectPasswordException();
        }
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException("customer not found"));
    }

    private String decrypt(PendingContactChange pending) {
        try {
            return otpCipher.decrypt(pending.getOtpCiphertext(), pending.getOtpNonce());
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Stored OTP could not be decrypted", e);
        }
    }

    // Best-effort security notice to the old address, sent only once the change has actually been committed.
    private void notifyAfterCommit(String to, String subject, String text) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    brevo.sendEmail(to, subject, text);
                } catch (RuntimeException e) {
                    log.warn("Could not send the security notice \"{}\"", subject, e);
                }
            }
        });
    }

    static String mask(String value, ContactType type) {
        if (type == ContactType.PHONE) {
            int keep = Math.min(3, value.length());
            return "*".repeat(value.length() - keep) + value.substring(value.length() - keep);
        }
        int at = value.indexOf('@');
        return at <= 0 ? "***" : value.charAt(0) + "***" + value.substring(at);
    }
}
