package com.sanitation.management.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReviewRequestDto(
        @NotNull
        @Min(1)
        @Max(5)
        Integer rating,

        String comment,

        @NotNull
        Long serviceRequestId


) {
}
