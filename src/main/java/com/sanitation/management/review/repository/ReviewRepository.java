package com.sanitation.management.review.repository;

import com.sanitation.management.review.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByServiceRequest_Id(Long serviceRequestId);

    Optional<Review> findByServiceRequest_Id(Long serviceRequestId);

    Page<Review> findByServiceRequest_Customer_Id(Long customerId, Pageable pageable);

    // Ownership is part of the query: someone else's review looks like one that doesn't exist.
    @EntityGraph(attributePaths = {"serviceRequest", "serviceRequest.customer"})
    Optional<Review> findByIdAndServiceRequest_Customer_Id(Long id, Long customerId);
}
