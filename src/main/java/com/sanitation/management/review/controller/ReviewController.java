package com.sanitation.management.review.controller;

import com.sanitation.management.security.AuthenticatedAccount;
import com.sanitation.management.review.dto.ReviewRequestDto;
import com.sanitation.management.review.dto.ReviewResponseDto;
import com.sanitation.management.review.dto.UpdateReviewDto;
import com.sanitation.management.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// The customer is always the authenticated one. No customer id is accepted from the client.
@RestController
@RequestMapping("/api/v1/review")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    // A review can only be left for a COMPLETED request that belongs to the customer; one review per request.
    @PostMapping
    public ResponseEntity<ReviewResponseDto> createReview(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @Valid @RequestBody ReviewRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(dto, account.id()));
    }

    @PatchMapping("/{reviewId}")
    public ResponseEntity<ReviewResponseDto> updateReview(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PathVariable Long reviewId,
            @Valid @RequestBody UpdateReviewDto dto) {
        return ResponseEntity.ok(reviewService.updateReview(reviewId, dto, account.id()));
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewResponseDto> getReview(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable Long reviewId) {
        return ResponseEntity.ok(reviewService.getReview(reviewId, account.id()));
    }

    @GetMapping("/my")
    public ResponseEntity<Page<ReviewResponseDto>> getMyReviews(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Pageable safe = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 50), pageable.getSort());
        return ResponseEntity.ok(reviewService.getMyReviews(account.id(), safe));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable Long reviewId) {
        reviewService.deleteReview(reviewId, account.id());
        return ResponseEntity.noContent().build();
    }
}
