package com.sanitation.management.auth.service;

import com.sanitation.management.auth.entity.DeliveryStatus;
import com.sanitation.management.auth.entity.PendingRegistration;
import com.sanitation.management.auth.repository.PendingRegistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.List;
import java.util.Map;


@Component
@Slf4j
@RequiredArgsConstructor
public class OtpDeliveryWorker {

    private static final String SUBJECT = "Verify your new account";

    private final PendingRegistrationRepository repo;
    private final OtpCipher otpCipher;
    private final BrevoClient brevo;

    @Scheduled(fixedDelay = 5000)
    public void poll() {
        List<PendingRegistration> due = repo.findTop50ByDeliveryStatusOrderByCreatedAtAsc(DeliveryStatus.PENDING);
        for (PendingRegistration pending : due) {
            process(pending);
        }
    }

    private void process(PendingRegistration pending) {
        Long id = pending.getId();
        try {
            if (pending.getExpiresAt().isBefore(Instant.now())) {
                repo.updateDeliveryStatus(id, DeliveryStatus.FAILED);
                log.warn("OTP expired before delivery for pending registration {}", id);
                return;
            }

            String otp = otpCipher.decrypt(pending.getOtpCiphertext(), pending.getOtpNonce());

            switch (pending.getOtpChannel()) {
                case EMAIL -> brevo.sendEmail(pending.getEmail(), SUBJECT, emailBody(otp));
                case SMS -> brevo.sendSms(pending.getPhoneNumber(), smsBody(otp));
            }

            repo.updateDeliveryStatus(id, DeliveryStatus.SENT);
        } catch (GeneralSecurityException | RuntimeException e) {
            log.error("OTP delivery failed for pending registration {}", id, e);
            repo.updateDeliveryStatus(id, DeliveryStatus.FAILED);
        }
    }

    private static String emailBody(String otp) {
        return "Verify your new account\n"
                + "To verify your email address, please use the following One Time Password (OTP):\n " + otp + "\n"
                + "Don't share this OTP with anyone";
    }

    private static String smsBody(String otp) {
        return "Your verification code is " + otp + ". Don't share it with anyone.";
    }


}
