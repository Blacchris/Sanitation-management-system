package com.sanitation.management.service_qoutation.repository;

import com.sanitation.management.service_qoutation.entity.ServiceQuotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceQuotationRepository extends JpaRepository<ServiceQuotation, Long> {
    boolean existsByServiceRequestId(Long serviceRequestId);
}
