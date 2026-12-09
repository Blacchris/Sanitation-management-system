package com.sanitation.management.review.repository;

import com.sanitation.management.review.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@Repository
public interface ReviewRepository extends JpaRepository<Review,Long> {

    boolean existsByServiceRequest_Id(Long serviceRequestId);

    Page<Review> findByServiceRequest_Customer_Id(Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {
            "serviceRequest",
            "serviceRequest.customer"
    })
    Optional<Review> findWithDetailsById(Long id);



}
