package com.sanitation.management.service_quotation.repository;

import com.sanitation.management.service_quotation.entity.ServiceQuotation;
import com.sanitation.management.service_quotation.entity.ServiceQuotationStatus;
import com.sanitation.management.service_request.entity.ServiceRequest;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@NullMarked
@Repository
public interface ServiceQuotationRepository extends JpaRepository<ServiceQuotation, Long> {

    boolean existsByServiceRequestId(Long serviceRequestId);

    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.customer"})
    @Query("SELECT q FROM ServiceQuotation q WHERE q.id = :id")
    Optional<ServiceQuotation> findByIdWithDetails(@Param("id") Long id);

    Optional<ServiceQuotation> findByServiceRequest(ServiceRequest request);

    // Customer-scoped: the customer id always comes from the JWT, never from the client.
    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.district", "serviceRequest.district.region"})
    Page<ServiceQuotation> findByServiceRequest_Customer_Id(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.district", "serviceRequest.district.region"})
    Page<ServiceQuotation> findByServiceRequest_Customer_IdAndStatusIn(
            Long customerId, Collection<ServiceQuotationStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.district", "serviceRequest.district.region"})
    Optional<ServiceQuotation> findByIdAndServiceRequest_Customer_Id(Long id, Long customerId);
}
