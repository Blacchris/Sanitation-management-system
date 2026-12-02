package com.sanitation.management.service_request.repository;

import com.sanitation.management.service_request.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest,Long> {
}
