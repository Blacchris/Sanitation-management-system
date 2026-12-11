package com.sanitation.management.payment.service;


import com.sanitation.management.common.exception.InvalidResourceStateException;
import com.sanitation.management.common.exception.PaymentNotFoundException;
import com.sanitation.management.common.exception.ResourceNotFoundException;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.payment.dto.*;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentAmountUtils;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.entity.PaymentStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;
    private final PaymentRepository paymentRepo;
    private final CustomerRepository customerRepo;
    private final ObjectMapper objectMapper;
    private final PaystackClient paystackClient;
    private final PaymentSettlementService settlement;

    /**
     * Key used to check webhook signatures. Defaults to the secret key. If your Paystack dashboard's
     * API configuration page shows a separate webhook signing secret, set paystack.webhook-secret to it.
     */
    @Value("${paystack.webhook-secret:${paystack.secret-key}}")
    private String webhookSecret;


    public InitiatePaymentResponse initiatePayment(long customerId, PaymentRequestDTO req) {

        Customer customer = customerRepo.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        // Ownership is part of the query: someone else's request looks exactly like a missing one.
        ServiceRequest serviceRequest = serviceRequestRepo.findByIdAndCustomerId(req.getServiceRequestId(), customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request", req.getServiceRequestId()));

        if (serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.COMPLETED) {
            throw new InvalidResourceStateException("This service must be completed before you can pay for it.");
        }

        ServiceQuotation serviceQuotation = serviceQuotationRepo.findByServiceRequest(serviceRequest)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation for service request", serviceRequest.getId()));

        if (serviceQuotation.getStatus() != ServiceQuotationStatus.ACCEPTED) {
            throw new InvalidResourceStateException("Only an accepted quotation can be paid.");
        }

        // Already paid?
        if (paymentRepo.existsByCustomer_IdAndServiceRequest_IdAndPaymentStatusIn(
                customerId, req.getServiceRequestId(), List.of(PaymentStatus.SUCCESS))) {
            throw new InvalidResourceStateException("This service has already been paid for.");
        }

        // An earlier attempt that is still open: ask Paystack what became of it before deciding anything.
        //TODO i need to handle concurrency here (Race condition) check-then-act
        Optional<Payment> open = paymentRepo
                .findFirstByCustomer_IdAndServiceRequest_IdAndPaymentStatusOrderByCreatedAtDesc(
                        customerId, req.getServiceRequestId(), PaymentStatus.PENDING);

        if (open.isPresent()) {
            Payment current = reconcile(open.get());

            if (current.getPaymentStatus() == PaymentStatus.SUCCESS) {
                throw new InvalidResourceStateException("This service has already been paid for.");
            }
            if (current.getPaymentStatus() == PaymentStatus.PENDING) {
                // Still genuinely open: resume the same checkout instead of creating a second payment.
                return new InitiatePaymentResponse(current.getReference());
            }
            // FAILED or ABANDONED: that attempt is over, fall through and start a fresh one.
        }

        BigDecimal amount = serviceQuotation.getAmount();
        long amountInPesewes = PaymentAmountUtils.toPesewas(amount);
        String reference = "sanilink-" + UUID.randomUUID();

        Payment payment = Payment.builder()
                .reference(reference)
                .serviceRequest(serviceRequest)
                .serviceQuotation(serviceQuotation)
                .customer(customer)
                .amount(amountInPesewes)
                .build();

        paymentRepo.save(payment);

        return new InitiatePaymentResponse(reference);
    }


    public PaymentStatusResponse paymentStatus(long customerId, String reference) {

        Payment payment = paymentRepo.findByReferenceAndCustomerId(reference, customerId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment initiation not found"));

        // Do not wait for the webhook: if it is late or lost, this is what lets the app learn the outcome.
        payment = reconcile(payment);

        String reason = payment.getFailureReason() != null ? payment.getFailureReason() : payment.getErrorMessage();

        return new PaymentStatusResponse(
                reference,
                payment.getPaymentInitializationStatus(),
                payment.getPaymentStatus(),
                payment.getAuthorizationUrl(),
                reason
        );
    }

    public void handleWebhook(String rawBody, String signature) {

        if (signature == null || !validSignature(rawBody, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        PaystackWebhookEvent event = parse(rawBody);
        if (!"charge.success".equals(event.event()) || event.data() == null) return;

        WebhookData data = event.data();
        settlement.settle(data.reference(), data);
    }

    /**
     * Brings a PENDING payment up to date by asking Paystack directly. Runs outside any DB transaction on purpose:
     * we never hold a connection or a row lock while waiting on a network call.
     */
    private Payment reconcile(Payment payment) {

        if (payment.getPaymentStatus() != PaymentStatus.PENDING) return payment;

        if (payment.getPaymentInitializationStatus() == PaymentInitializationStatus.FAILED) {
            // Paystack rejected the initialization: this payment can never be paid.
            settlement.close(payment.getReference(), PaymentStatus.FAILED, payment.getErrorMessage());
            return reload(payment);
        }

        if (payment.getPaymentInitializationStatus() != PaymentInitializationStatus.INITIALIZED) {
            return payment;   // the worker has not sent it to Paystack yet; nothing to verify
        }

        try {
            VerifyResponse res = paystackClient.verify(payment.getReference());
            if (res != null && res.data() != null) {
                settlement.settle(payment.getReference(), res.data());
            }
        } catch (RestClientException ex) {
            log.warn("Could not verify {} with Paystack: {}", payment.getReference(), ex.getMessage());
        }

        return reload(payment);
    }

    private Payment reload(Payment payment) {
        return paymentRepo.findByReference(payment.getReference()).orElse(payment);
    }

    private boolean validSignature(String rawBody, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            String expected = HexFormat.of().formatHex(mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private PaystackWebhookEvent parse(String rawBody) {
        return objectMapper.readValue(rawBody, PaystackWebhookEvent.class);
    }


}
