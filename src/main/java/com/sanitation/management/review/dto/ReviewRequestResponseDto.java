package com.sanitation.management.review.dto;

import java.time.LocalDateTime;

public record ReviewRequestResponseDto(
        String comment,
        Long reviewId,
        Integer rating,
        LocalDateTime createdAt
) {
}
