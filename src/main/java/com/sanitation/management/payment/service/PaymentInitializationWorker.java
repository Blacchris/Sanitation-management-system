package com.sanitation.management.payment.service;

import com.sanitation.management.payment.dto.InitializeRequest;
import com.sanitation.management.payment.dto.InitializeResponse;
import com.sanitation.management.payment.dto.PaystackErrorResponse;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentInitializationWorker {

    /** After a 401/403 (bad key, blocked IP) stop hammering Paystack, then try again. */
    private static final Duration PAUSE_AFTER_AUTH_ERROR = Duration.ofMinutes(5);

    private final PaystackClient paystackClient;
    private final PaymentRepository paymentRepo;
    private final ObjectMapper objectMapper;

    @Value("${paystack.callback-url}")
    private String callbackUrl;

    private volatile Instant pausedUntil = Instant.EPOCH;

    @Scheduled(fixedDelay = 2000)
    public void pull() {
        if (isPaused()) return;

        List<Payment> batch = paymentRepo.findAllByPaymentInitializationStatus(PaymentInitializationStatus.PENDING);

        for (Payment p : batch) {
            if (isPaused()) return;
            try {
                initiatePayment(p);
            } catch (Exception ex) {
                // One bad payment must never stop the others from being processed.
                log.error("Unexpected error initializing payment {}", p.getReference(), ex);
            }
        }
    }

    private boolean isPaused() {
        return Instant.now().isBefore(pausedUntil);
    }

    private void initiatePayment(Payment payment) {

        try {
            InitializeResponse res = paystackClient.initialize(
                    new InitializeRequest(
                            payment.getCustomer().getEmail(),
                            payment.getAmount(),
                            payment.getReference(),
                            payment.getCurrency(),
                            callbackUrl
                    )
            );


            log.info("[PAYSTACK PAYMENT INITIALIZATION]\n status : {} \n message : {}"
                    , res.status(), res.message());

            String authorization_url = res.data().authorizationUrl();
            payment.setAuthorizationUrl(authorization_url);
            payment.setPaymentInitializationStatus(PaymentInitializationStatus.INITIALIZED);
            paymentRepo.save(payment);

        }catch (RestClientResponseException ex) {

            PaystackErrorResponse err = displayLogs(ex);

            if (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 403) {
                pausedUntil = Instant.now().plus(PAUSE_AFTER_AUTH_ERROR);
                log.error("Paystack rejected our credentials; pausing initialization for {}", PAUSE_AFTER_AUTH_ERROR);
            }
            //TODO: I need an endpoint for admins to resolve clients invalid credentials like emails, reference, amount
            else if (ex.getStatusCode().value() == 400) {
                payment.setStatusCode(ex.getStatusCode().value());
                payment.setErrorMessage(err.message());
                payment.setPaymentInitializationStatus(PaymentInitializationStatus.FAILED);
                paymentRepo.save(payment);
            }

        } catch (ResourceAccessException ex) {
            log.error(
                    "Communication problem with Paystack: {}",
                    ex.getMessage(),
                    ex
            );
        }

    }


    private PaystackErrorResponse displayLogs(RestClientResponseException ex) {
        log.error("Status: {}", ex.getStatusCode().value());

        PaystackErrorResponse error;
        try {
            error = objectMapper.readValue(ex.getResponseBodyAsString(), PaystackErrorResponse.class);
        } catch (Exception parseFailure) {
            // e.g. a 502 HTML page from a gateway in front of Paystack
            log.error("Paystack error body was not JSON: {}", ex.getResponseBodyAsString());
            return new PaystackErrorResponse(false, "Unreadable error response from Paystack", null, null, null, null);
        }

        log.error("Message: {}", error.message());
        log.error("Type: {}", error.type());
        log.error("Code: {}", error.code());
        if (error.meta() != null) {
            log.error("Next step: {}", error.meta().nextStep());
        }

        return error;
    }

}
