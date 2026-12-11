package com.sanitation.management.review.service;

import com.sanitation.management.common.exception.ReviewAlreadyExistException;
import com.sanitation.management.common.exception.ReviewNotFoundException;
import com.sanitation.management.common.exception.ServiceRequestNotCompletedException;
import com.sanitation.management.common.exception.ServiceRequestNotFoundException;
import com.sanitation.management.review.dto.ReviewRequestDto;
import com.sanitation.management.review.dto.ReviewResponseDto;
import com.sanitation.management.review.dto.UpdateReviewDto;
import com.sanitation.management.review.entity.Review;
import com.sanitation.management.review.repository.ReviewRepository;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Every method takes the customer id from the authenticated JWT (see ReviewController), never from the client. */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ServiceRequestRepository serviceRequestRepository;

    @Transactional
    public ReviewResponseDto createReview(ReviewRequestDto dto, Long customerId) {
        // Not the caller's request, or not found: same answer
        ServiceRequest serviceRequest = serviceRequestRepository.findByIdAndCustomerId(dto.serviceRequestId(), customerId)
                .orElseThrow(() -> new ServiceRequestNotFoundException("service request not found"));

        if (serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.COMPLETED) {
            throw new ServiceRequestNotCompletedException("service request not completed");
        }
        if (reviewRepository.existsByServiceRequest_Id(serviceRequest.getId())) {
            throw new ReviewAlreadyExistException("duplicate review");
        }

        var review = new Review();
        review.setRating(dto.rating());
        review.setComment(clean(dto.comment()));
        review.setServiceRequest(serviceRequest);
        review.setCreatedAt(LocalDateTime.now());
        return toResponse(reviewRepository.save(review));
    }

    @Transactional
    public ReviewResponseDto updateReview(Long reviewId, UpdateReviewDto dto, Long customerId) {
        var review = findOwned(reviewId, customerId);
        if (dto.rating() != null) {
            review.setRating(dto.rating());
        }
        if (dto.comment() != null) {
            review.setComment(clean(dto.comment())); // blank clears it
        }
        review.setUpdatedAt(LocalDateTime.now());
        return toResponse(review);
    }

    @Transactional(readOnly = true)
    public ReviewResponseDto getReview(Long reviewId, Long customerId) {
        return toResponse(findOwned(reviewId, customerId));
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponseDto> getMyReviews(Long customerId, Pageable pageable) {
        return reviewRepository.findByServiceRequest_Customer_Id(customerId, pageable).map(ReviewService::toResponse);
    }

    @Transactional
    public void deleteReview(Long reviewId, Long customerId) {
        reviewRepository.delete(findOwned(reviewId, customerId));
    }

    private Review findOwned(Long reviewId, Long customerId) {
        return reviewRepository.findByIdAndServiceRequest_Customer_Id(reviewId, customerId)
                .orElseThrow(() -> new ReviewNotFoundException("review not found"));
    }

    private static String clean(String comment) {
        if (comment == null) {
            return null;
        }
        var trimmed = comment.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static ReviewResponseDto toResponse(Review review) {
        return new ReviewResponseDto(
                review.getComment(), review.getId(), review.getRating(), review.getCreatedAt(), review.getUpdatedAt());
    }
}
