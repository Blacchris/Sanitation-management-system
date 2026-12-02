package com.sanitation.management.payment.service;


import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final ServiceRequestRepository serviceRequestRepo;





}
