package com.sanitation.management.customer.service;

import com.sanitation.management.auth.entity.DeliveryStatus;
import com.sanitation.management.auth.service.BrevoClient;
import com.sanitation.management.auth.service.OtpCipher;
import com.sanitation.management.customer.entity.ContactType;
import com.sanitation.management.customer.entity.PendingContactChange;
import com.sanitation.management.customer.repository.PendingContactChangeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.List;

/** Sends the codes for email and phone changes to the NEW address or number, same outbox idea as OtpDeliveryWorker. */
@Component
@Slf4j
@RequiredArgsConstructor
public class ContactChangeDeliveryWorker {

    private final PendingContactChangeRepository repo;
    private final OtpCipher otpCipher;
    private final BrevoClient brevo;

    @Scheduled(fixedDelay = 5000)
    public void poll() {
        List<PendingContactChange> due = repo.findTop50ByDeliveryStatusOrderByCreatedAtAsc(DeliveryStatus.PENDING);
        for (PendingContactChange pending : due) {
            process(pending);
        }
    }

    private void process(PendingContactChange pending) {
        Long id = pending.getId();
        try {
            if (pending.getExpiresAt().isBefore(Instant.now())) {
                repo.updateDeliveryStatus(id, DeliveryStatus.FAILED);
                return;
            }
            String otp = otpCipher.decrypt(pending.getOtpCiphertext(), pending.getOtpNonce());
            if (pending.getContactType() == ContactType.EMAIL) {
                brevo.sendEmail(pending.getNewValue(), "Confirm your new email address",
                        "Use this code to confirm your new email address:\n " + otp + "\nDon't share this code with anyone");
            } else {
                brevo.sendSms(pending.getNewValue(), "Your verification code is " + otp + ". Don't share it with anyone.");
            }
            repo.updateDeliveryStatus(id, DeliveryStatus.SENT);
        } catch (GeneralSecurityException | RuntimeException e) {
            log.error("Contact-change code delivery failed for pending change {}", id, e);
            repo.updateDeliveryStatus(id, DeliveryStatus.FAILED);
        }
    }
}
