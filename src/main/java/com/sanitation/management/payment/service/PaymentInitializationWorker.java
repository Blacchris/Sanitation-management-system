package com.sanitation.management.payment.service;

import com.sanitation.management.payment.dto.InitializeRequest;
import com.sanitation.management.payment.dto.InitializeResponse;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentInitializationWorker {

    private final PaystackClient paystackClient;
    private final PaymentRepository paymentRepo;

    @Scheduled(fixedDelayString = "${paystack.poll-delay-ms:2000}")
    public void pull() {
        List<Payment> due = paymentRepo.findAllByPaymentInitializationStatus(PaymentInitializationStatus.PENDING);

        for (Payment payment : due) {
            initiatePayment(payment);
        }
    }

    private void initiatePayment(Payment payment) {

        try {
            String email = payment.getCustomer().getEmail();
            String currency = payment.getCurrency();
            String reference = payment.getReference();
            long amount = payment.getAmount();

            InitializeResponse response = paystackClient.initialize(
                    new InitializeRequest(
                    email, amount, reference, currency, "CALLBACK_URL")
            );

            String authorization_url = response.data().authorizationUrl();
            payment.setAuthorizationUrl(authorization_url);
            payment.setPaymentInitializationStatus(PaymentInitializationStatus.INITIALIZED);
            paymentRepo.save(payment);

        } catch (Exception e) {

        }

    }


}
