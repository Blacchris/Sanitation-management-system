package com.sanitation.management.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Both fields optional: only what is sent changes. A blank comment clears it. */
public record UpdateReviewDto(
        @Min(1) @Max(5) Integer rating,
        @Size(max = 500) String comment
) {
}
