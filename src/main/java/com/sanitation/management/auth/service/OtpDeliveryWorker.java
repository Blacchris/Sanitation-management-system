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

    @Scheduled(fixedDelayString = "${otp.poll-delay-ms:5000}")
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

    @Slf4j
    @Component
    public static class BrevoClient {

        private final RestClient http;
        private final String senderEmail;
        private final String senderName;
        private final String smsSender;
        private final String defaultCountryCode;

        public BrevoClient(RestClient.Builder builder,
                           @Value("${brevo.api-key}") String apiKey,
                           @Value("${brevo.base-url:https://api.brevo.com/v3}") String baseUrl,
                           @Value("${brevo.email.sender-email}") String senderEmail,
                           @Value("${brevo.email.sender-name:Sanitation Management}") String senderName,
                           @Value("${brevo.sms.sender:Sanitation}") String smsSender,
                           @Value("${brevo.sms.default-country-code:233}") String defaultCountryCode) {
            this.http = builder
                    .baseUrl(baseUrl)
                    .defaultHeader("api-key", apiKey)
                    .defaultHeader("accept", "application/json")
                    .build();
            this.senderEmail = senderEmail;
            this.senderName = senderName;
            this.smsSender = smsSender;
            this.defaultCountryCode = defaultCountryCode;
        }

        public void sendEmail(String to, String subject, String text) {
            Map<String, Object> body = Map.of(
                    "sender", Map.of("name", senderName, "email", senderEmail),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "textContent", text);
            post("/smtp/email", body);
        }

        public void sendSms(String phone, String content) {

            log.info("Brevo SMS sender: '{}', length: {}",
                    smsSender, smsSender.length());

            Map<String, Object> body = Map.of(
                    "sender", smsSender,
                    "recipient", toInternational(phone),
                    "content", content,
                    "type", "transactional"
            );

            post("/transactionalSMS/send", body);
        }
        private void post(String path, Map<String, Object> body) {
            http.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        }

        /** Brevo wants country code + number, no '+': +233244... / 0244... / 00233244... -> 233244... */
        String toInternational(String phone) {
            String p = phone.trim();
            if (p.startsWith("+")) return p.substring(1);
            if (p.startsWith("00")) return p.substring(2);
            if (p.startsWith("0")) return defaultCountryCode + p.substring(1);
            return p;
        }
    }
}
