package com.sanitation.management.review.dto;

import java.time.LocalDateTime;

public record ReviewResponseDto(
        String comment,
        Long reviewId,
        Integer rating,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
