package com.sanitation.management.service_request.repository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@NullMarked
@Repository
public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest,Long> {

    Page<ServiceRequest> findByServiceRequestStatus(ServiceRequestStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"customer","district","administrator"})
    Optional<ServiceRequest> findWithDetailsById(Long id);

    Optional<ServiceRequest> findByIdAndCustomerId(Long id, Long customerId);

    Page<ServiceRequest> findByCustomerId(Long customerId, Pageable pageable);

    Page<ServiceRequest> findByCustomerIdAndServiceRequestStatus(Long customerId, @Nullable ServiceRequestStatus status, Pageable pageable);
}
