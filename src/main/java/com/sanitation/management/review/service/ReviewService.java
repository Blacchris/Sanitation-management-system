package com.sanitation.management.review.service;

import com.sanitation.management.common.exception.CustomerNotFoundException;
import com.sanitation.management.common.exception.ReviewAlreadyExistException;
import com.sanitation.management.common.exception.ReviewNotFoundException;
import com.sanitation.management.common.exception.ReviewOwnershipException;
import com.sanitation.management.common.exception.ServiceRequestNotCompletedException;
import com.sanitation.management.common.exception.ServiceRequestNotFoundException;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.review.dto.ReviewRequestDto;
import com.sanitation.management.review.dto.ReviewRequestResponseDto;
import com.sanitation.management.review.dto.UpdateReviewDto;
import com.sanitation.management.review.dto.ReviewResponseDto;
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

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public ReviewResponseDto updateReview(UpdateReviewDto updateReviewDto, Long customerId){
        var review = getReview(updateReviewDto.reviewId());

        var reviewCustomerId = review.getServiceRequest().getCustomer().getId();

        validateReviewOwner(reviewCustomerId,customerId);

        var now = LocalDateTime.now();

        String comment = updateReviewDto.comment() == null? null: updateReviewDto.comment().trim();
        Integer rating = updateReviewDto.rating() == null? null: updateReviewDto.rating();

        if(comment != null ){
            review.setComment(comment);
        }

        if(rating != null ){
            review.setRating(rating);
        }

        review.setUpdatedAt(now);

        return toReviewResponse(review);
    }

public ReviewResponseDto getReview(Long reviewId,Long customerId){
        var review = getReview(reviewId);
        validateReviewOwner(review.getServiceRequest().getCustomer().getId(),customerId);
       return toReviewResponse(review);
}


public Page<ReviewResponseDto> getAllReview(Long customerId, Pageable pageable){
        if(!customerRepository.existsById(customerId)){
            throw new CustomerNotFoundException("customer not found");
        }
        return reviewRepository.findByServiceRequest_Customer_Id(customerId,pageable).map(review-> toReviewResponse(review));

}


    public ReviewRequestResponseDto createReview(ReviewRequestDto reviewRequestDto, Long customerId){

        var serviceRequest = getServiceRequest(reviewRequestDto.serviceRequestId());
        var serviceRequestCustomerId = serviceRequest.getCustomer().getId();
        validateReviewOwner(serviceRequestCustomerId,customerId);
        checkRequestStatus(serviceRequest);
        checkDuplicate(serviceRequest);

        var comment = reviewRequestDto.comment() == null? null : reviewRequestDto.comment().trim();

        var now = LocalDateTime.now();

        var createReview = new Review();

        createReview.setRating(reviewRequestDto.rating());
        createReview.setComment(comment);
        createReview.setServiceRequest(serviceRequest);
        createReview.setCreatedAt(now);
        reviewRepository.save(createReview);

        return toReviewRequestResponse(createReview);
    }

    public void deleteReview(Long reviewId, Long customerId){
        var review = getReview(reviewId);

               validateReviewOwner(review.getServiceRequest().getCustomer().getId(),customerId);

      reviewRepository.delete(review);
    }



    private void validateReviewOwner(Long reviewOwnerCustomerId, Long customerId){

        if(!reviewOwnerCustomerId.equals(customerId)){
            throw new ReviewOwnershipException("review not owned");
        }

    }

    private void checkRequestStatus(ServiceRequest serviceRequest){
        if(serviceRequest.getServiceRequestStatus() != ServiceRequestStatus.COMPLETED){

            throw new ServiceRequestNotCompletedException("service request not completed");
        }


    }

    private void checkDuplicate(ServiceRequest serviceRequest){
        if(reviewRepository.existsByServiceRequest_Id(serviceRequest.getId())){

            throw  new ReviewAlreadyExistException("duplicate review");
        }

    }

    private ServiceRequest getServiceRequest(Long id){
    return   serviceRequestRepository

             .findWithDetailsById(id).orElseThrow(()-> new ServiceRequestNotFoundException("service request not found"));

    }

    private Review getReview(Long id){
        return reviewRepository
                .findWithDetailsById(id).orElseThrow(()-> new ReviewNotFoundException("review not found"));
    }


        private ReviewRequestResponseDto toReviewRequestResponse(Review review){
        return new ReviewRequestResponseDto(
                review.getComment(),
                review.getId(),
                review.getRating(),
                review.getCreatedAt());
        }

        private ReviewResponseDto toReviewResponse(Review review){
            return new ReviewResponseDto(
                    review.getComment(),
                    review.getId(),
                    review.getRating(),
                    review.getCreatedAt(),
                    review.getUpdatedAt());
        }
}
