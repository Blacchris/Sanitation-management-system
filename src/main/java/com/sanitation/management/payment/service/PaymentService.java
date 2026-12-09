package com.sanitation.management.payment.service;


import com.sanitation.management.common.exception.PaymentNotFoundException;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.notification.entity.Notification;
import com.sanitation.management.notification.entity.NotificationStatus;
import com.sanitation.management.notification.repository.NotificationRepository;
import com.sanitation.management.payment.dto.*;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentAmountUtils;
import com.sanitation.management.payment.entity.PaymentStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
public class PaymentService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;
    private final PaymentRepository paymentRepo;
    private final CustomerRepository customerRepo;
    private final String secretKey;
    private final ObjectMapper objectMapper;
    private final NotificationRepository notificationRepo;

    public PaymentService(
            ServiceRequestRepository serviceRequestRepo,
            ServiceQuotationRepository serviceQuotationRepo,
            PaymentRepository paymentRepo, CustomerRepository customerRepo,
            @Value("${paystack.secret-key}") String paystackSecretKey,
            ObjectMapper objectMapper,
            NotificationRepository notificationRepo
    ) {
        this.serviceRequestRepo = serviceRequestRepo;
        this.serviceQuotationRepo = serviceQuotationRepo;
        this.paymentRepo = paymentRepo;
        this.customerRepo = customerRepo;
        this.secretKey = paystackSecretKey;
        this.objectMapper = objectMapper;
        this.notificationRepo = notificationRepo;
    }

    public InitiatePaymentResponse initiatePayment(long customerId, PaymentRequestDTO req) {

        Customer customer = customerRepo.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer with this id: " + customerId + " cannot be found"));

        ServiceRequest serviceRequest = serviceRequestRepo.findById(req.getServiceRequestId())
                .orElseThrow(() -> new RuntimeException("Service Request with Id: " + req.getServiceRequestId() + " not found"));

        //TODO i need to handle concurrency here (Race condition) check-then-act
        if (paymentRepo.existsByCustomer_IdAndServiceRequest_IdAndPaymentStatusIn(
                customerId,
                req.getServiceRequestId(),
                List.of(PaymentStatus.PENDING, PaymentStatus.SUCCESS)
        )) {
            throw new IllegalStateException(
                    "Payment already initiated or payment completed"
            );
        }

        if (!Objects.equals(serviceRequest.getCustomer().getId(), customerId)) {
            throw new RuntimeException("Service request with id: " + serviceRequest.getId() + " does not belong to this customer with id: " + customerId);
        }

        if (serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.COMPLETED) {
            throw new RuntimeException("Service Request with Id: " + req.getServiceRequestId() + " is not completed, Service must be completed before payment");
        }

        ServiceQuotation serviceQuotation = serviceQuotationRepo.findById(req.getServiceQuotationId())
                .orElseThrow(() -> new RuntimeException("Service Quotation with Id: " + req.getServiceQuotationId() + " not found"));

        if (!Objects.equals(serviceQuotation.getServiceRequest().getId(), serviceRequest.getId())) {
            throw new RuntimeException("Quotation with id: " + serviceQuotation.getId() + " does not belong to this service request");
        }

        if (serviceQuotation.getStatus() != ServiceQuotationStatus.ACCEPTED) {
            throw new RuntimeException("Only accepted quotations can be paid");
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

        paymentRepo.saveAndFlush(payment);

        return new InitiatePaymentResponse(reference);
    }


    public PaymentStatusResponse paymentStatus(long customerId, String reference) {

        Payment payment = paymentRepo.findByReferenceAndCustomerId(reference,customerId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment initiation not found"));

        return new PaymentStatusResponse(
                reference,
                payment.getPaymentInitializationStatus(),
                payment.getAuthorizationUrl(),
                payment.getFailureReason()
        );
    }

    @Transactional
    public void handleWebhook(String rawBody, String signature) {

        if (signature == null || !validSignature(rawBody, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        PaystackWebhookEvent event = parse(rawBody);
        if (!"charge.success".equals(event.event())) return;

        WebhookData data = event.data();

        Payment p = paymentRepo.findByReference(data.reference()).orElse(null);
        if (p == null) {
            log.warn("Webhook for unknown reference {}", data.reference()); return;
        }

        if (p.getPaymentStatus() == PaymentStatus.SUCCESS) return;   // duplicate delivery

        if (!"success".equals(data.status())
                || p.getAmount() != data.amount()
                || !p.getCurrency().equals(data.currency())) {
            log.error("Webhook mismatch for {}: {}", data.reference(), data);
            return;                                           // don't mark paid
        }

        p.setPaymentStatus(PaymentStatus.SUCCESS);
        p.setGatewayTransactionId(String.valueOf(data.id()));
        p.setMethod(data.channel());
        p.setPaidAt(data.paidAt().toLocalDateTime());

        Notification notification = Notification.builder()
                .customer(p.getCustomer())
                .serviceRequest(p.getServiceRequest())
                .serviceQuotation(p.getServiceQuotation())
                .payment(p)
                .notificationStatus(NotificationStatus.PAYMENT_RECEIVED)
                .title("Payment Successful")
                .message("Your payment has been received successfully. Your service request is now confirmed. Thank you for choosing our service.")
                .build();
        notificationRepo.save(notification);
    }

    private boolean validSignature(String rawBody, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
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
