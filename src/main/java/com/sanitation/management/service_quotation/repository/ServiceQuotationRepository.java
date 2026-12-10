package com.sanitation.management.service_quotation.repository;

import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import org.springframework.data.jpa.repository.EntityGraph;
import com.sanitation.management.service_request.entity.ServiceRequest;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@NullMarked
@Repository
public interface ServiceQuotationRepository extends JpaRepository<ServiceQuotation, Long> {
    boolean existsByServiceRequestId(Long serviceRequestId);



    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.customer"})
    @Query("SELECT q FROM ServiceQuotation q WHERE q.id = :id")
    Optional<ServiceQuotation> findByIdWithDetails(@Param("id") Long id);

   Optional<ServiceQuotation> findByServiceRequest(ServiceRequest request);
}
