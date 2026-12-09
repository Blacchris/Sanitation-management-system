package com.sanitation.management.service_quotation.repository;

import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_request.entity.ServiceRequest;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@NullMarked
@Repository
public interface ServiceQuotationRepository extends JpaRepository<ServiceQuotation, Long> {
   Optional<ServiceQuotation> findByServiceRequest(ServiceRequest request);
}
