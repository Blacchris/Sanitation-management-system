package com.sanitation.management.payment.service;


import com.sanitation.management.common.exception.PaymentNotFoundException;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.payment.dto.InitiatePaymentResponse;
import com.sanitation.management.payment.dto.PaymentRequestDTO;
import com.sanitation.management.payment.dto.PaymentStatusResponse;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentAmountUtils;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_qoutation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;
    private final PaymentRepository paymentRepo;
    private final CustomerRepository customerRepo;

    public InitiatePaymentResponse initiatePayment(long customerId, PaymentRequestDTO req) {

        Customer customer = customerRepo.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer with this id: " + customerId + " cannot be found"));

        ServiceRequest serviceRequest = serviceRequestRepo.findById(req.getServiceRequestId())
                .orElseThrow(() -> new RuntimeException("Service Request with Id: " + req.getServiceRequestId() + " not found"));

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






}
