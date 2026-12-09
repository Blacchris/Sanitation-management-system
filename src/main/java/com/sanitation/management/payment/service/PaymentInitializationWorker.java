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

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentInitializationWorker {

    private final PaystackClient paystackClient;
    private final PaymentRepository paymentRepo;
    private final ObjectMapper objectMapper;

    @Value("${paystack.callback-url}")
    private String callbackUrl;

    private final AtomicBoolean paused = new AtomicBoolean(false);

    @Scheduled(fixedDelay = 2000)
    public void pull() {
        List<Payment> batch = paymentRepo.findAllByPaymentInitializationStatus(PaymentInitializationStatus.PENDING);

        for (Payment p : batch) {
            if (paused.get()) return;
            initiatePayment(p);
        }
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
                paused.compareAndExchange(false, true);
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
        PaystackErrorResponse error = objectMapper.readValue(
                        ex.getResponseBodyAsString(),
                        PaystackErrorResponse.class
                );

        log.error("Status: {}", ex.getStatusCode().value());
        log.error("Message: {}", error.message());
        log.error("Type: {}", error.type());
        log.error("Code: {}", error.code());
        log.error("Next step: {}", error.meta().nextStep());

        return error;
    }

}
