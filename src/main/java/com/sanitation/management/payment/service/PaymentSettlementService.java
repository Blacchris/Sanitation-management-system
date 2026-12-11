package com.sanitation.management.payment.service;

import com.sanitation.management.notification.entity.Notification;
import com.sanitation.management.notification.entity.NotificationStatus;
import com.sanitation.management.notification.repository.NotificationRepository;
import com.sanitation.management.payment.dto.WebhookData;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The single place where a payment's outcome is written. Both the webhook and the verify call go through here.
 *
 * It is a separate bean on purpose: @Transactional works through a Spring proxy, so a method called from another
 * method of the SAME class bypasses it. PaymentService must call this bean for the transaction to exist.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentSettlementService {

    /** A payment still unpaid after this long is treated as abandoned so the customer can start a fresh one. */
    private static final Duration OPEN_PAYMENT_TTL = Duration.ofHours(24);

    private final PaymentRepository paymentRepo;
    private final NotificationRepository notificationRepo;

    /**
     * Applies what Paystack says happened. Idempotent: SUCCESS is terminal, so duplicate webhooks,
     * a webhook racing a verify call, and retries are all harmless.
     */
    @Transactional
    public void settle(String reference, WebhookData data) {

        Payment p = paymentRepo.lockByReference(reference).orElse(null);
        if (p == null) {
            log.warn("Paystack result for unknown reference {}", reference);
            return;
        }

        if (p.getPaymentStatus() == PaymentStatus.SUCCESS) return;   // already settled

        String outcome = data.status();
        if ("success".equals(outcome)) {
            markSuccess(p, data);
        } else if ("failed".equals(outcome)) {
            markFailed(p, data.gatewayResponse());
        } else {
            // pending / ongoing / abandoned / anything else Paystack may add: not final, leave it open
            expireIfStale(p);
        }
    }

    /** Closes a still-PENDING payment that can never complete (e.g. Paystack rejected the initialization). */
    @Transactional
    public void close(String reference, PaymentStatus terminal, String reason) {
        paymentRepo.lockByReference(reference).ifPresent(p -> {
            if (p.getPaymentStatus() != PaymentStatus.PENDING) return;
            p.setPaymentStatus(terminal);
            p.setFailureReason(reason);
        });
    }

    private void markSuccess(Payment p, WebhookData data) {

        if (p.getAmount() != data.amount() || !p.getCurrency().equals(data.currency())) {
            log.error("Paystack result mismatch for {}: expected {} {} but got {}", p.getReference(),
                    p.getAmount(), p.getCurrency(), data);
            return;                                           // never mark paid on a mismatch
        }

        p.setPaymentStatus(PaymentStatus.SUCCESS);
        p.setFailureReason(null);
        p.setGatewayTransactionId(data.id() == null ? null : String.valueOf(data.id()));
        p.setMethod(data.channel());
        p.setPaidAt(data.paidAt() == null ? LocalDateTime.now() : data.paidAt().toLocalDateTime());

        notify(p, NotificationStatus.PAYMENT_RECEIVED, "Payment Successful",
                "Your payment for service request #" + p.getServiceRequest().getId()
                        + " has been received. Thank you for choosing our service.");
    }

    private void markFailed(Payment p, String reason) {

        if (p.getPaymentStatus() != PaymentStatus.PENDING) return;

        p.setPaymentStatus(PaymentStatus.FAILED);
        p.setFailureReason(reason == null || reason.isBlank() ? "Payment failed" : reason);

        notify(p, NotificationStatus.PAYMENT_FAILED, "Payment Failed",
                "Your payment for service request #" + p.getServiceRequest().getId()
                        + " could not be completed. You can try again.");
    }

    private void expireIfStale(Payment p) {
        if (p.getPaymentStatus() == PaymentStatus.PENDING
                && p.getCreatedAt().isBefore(LocalDateTime.now().minus(OPEN_PAYMENT_TTL))) {
            p.setPaymentStatus(PaymentStatus.ABANDONED);
        }
    }

    private void notify(Payment p, NotificationStatus status, String title, String message) {
        notificationRepo.save(Notification.builder()
                .customer(p.getCustomer())
                .serviceRequest(p.getServiceRequest())
                .serviceQuotation(p.getServiceQuotation())
                .payment(p)
                .notificationStatus(status)
                .title(title)
                .message(message)
                .build());
    }
}
