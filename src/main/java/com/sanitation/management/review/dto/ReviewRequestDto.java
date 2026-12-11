package com.sanitation.management.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Rating (1-5 stars) is required; the comment is optional. The customer comes from the JWT, never from the body. */
public record ReviewRequestDto(
        @NotNull @Min(1) @Max(5) Integer rating,
        @Size(max = 500) String comment,
        @NotNull Long serviceRequestId
) {
}
