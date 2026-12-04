package com.sanitation.management.service_request.repository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest,Long> {

    @Override
    @EntityGraph(attributePaths = {"customer","district"})
    @NonNull
    Page<ServiceRequest> findAll(@NonNull Pageable pageable);


}
