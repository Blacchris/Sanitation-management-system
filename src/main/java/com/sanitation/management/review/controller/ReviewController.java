package com.sanitation.management.review.controller;

import com.sanitation.management.review.dto.ReviewRequestDto;
import com.sanitation.management.review.dto.ReviewRequestResponseDto;
import com.sanitation.management.review.dto.ReviewResponseDto;
import com.sanitation.management.review.dto.UpdateReviewDto;
import com.sanitation.management.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/review")
@RequiredArgsConstructor
public class ReviewController {


    private final ReviewService reviewService;

    @PostMapping("/create-review/{customerId}")
    public ResponseEntity<ReviewRequestResponseDto> createReview (
          @Valid  @RequestBody ReviewRequestDto reviewRequestDto,
            @PathVariable Long customerId){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(reviewRequestDto,customerId));
    }

    @PatchMapping("/update-review/{customerId}")
    public ResponseEntity<ReviewResponseDto> updateReview(
            @Valid  @RequestBody UpdateReviewDto updateReviewDto,
            @PathVariable  Long customerId){
        return ResponseEntity.ok().body(reviewService.updateReview(updateReviewDto,customerId));
    }

    @GetMapping("/get-review/{reviewId}/{customerId}")
    public ResponseEntity <ReviewResponseDto> getReview(
            @PathVariable Long reviewId,
            @PathVariable Long customerId){
        return ResponseEntity.ok().body(reviewService.getReview(reviewId,customerId));
    }

    @GetMapping("/get-all-review/{customerId}")
    public ResponseEntity<Page<ReviewResponseDto>> getAllReview(
           @PathVariable Long customerId,
            Pageable pageable){
        return ResponseEntity.ok().body(reviewService.getAllReview(customerId,pageable));
    }

    @DeleteMapping("/delete-request/{reviewId}/{customerId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long reviewId,
            @PathVariable Long customerId){
        reviewService.deleteReview(reviewId,customerId);
        return ResponseEntity.noContent().build();
    }





}
