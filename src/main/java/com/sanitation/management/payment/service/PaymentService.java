package com.sanitation.management.payment.service;


import com.sanitation.management.payment.dto.InitializeRequest;
import com.sanitation.management.payment.dto.InitiatePaymentResponse;
import com.sanitation.management.payment.dto.PaymentRequestDTO;
import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.repository.PaymentRepository;
import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import com.sanitation.management.service_qoutation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ServiceRequestRepository serviceRequestRepo;
    private final ServiceQuotationRepository serviceQuotationRepo;
    private final PaymentRepository paymentRepo;

    @Transactional
    public InitiatePaymentResponse initiatePayment(PaymentRequestDTO req) {

        ServiceRequest serviceRequest = serviceRequestRepo.findById(req.getServiceRequestId())
                .orElseThrow(() -> new RuntimeException("Service Request with Id: " + req.getServiceRequestId() + " not found"));

        if (serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.COMPLETED) {
            throw new RuntimeException("Service Request with Id: " + req.getServiceRequestId() + " is not completed");
        }

        ServiceQuotation serviceQuotation = serviceQuotationRepo.findById(req.getServiceQuotationId())
                .orElseThrow(() -> new RuntimeException("Service Quotation with Id: " + req.getServiceQuotationId() + " not found"));

        if (serviceQuotation.getServiceRequest().getId() != serviceRequest.getId()) {
            throw new RuntimeException("Invalid Service Quotation with Id: " + serviceQuotation.getId());
        }

        String reference = "PAY-" + UUID.randomUUID();
        BigDecimal amount = serviceQuotation.getAmount();

        Payment payment = Payment.builder()
                .reference(reference)
                .serviceRequest(serviceRequest)
                .serviceQuotation(serviceQuotation)
                .amount(amount)
                .build();

        paymentRepo.save(payment);


    }





}
