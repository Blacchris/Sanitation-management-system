package com.sanitation.management.service_request.dto;

import com.sanitation.management.service_request.entity.GhanaRegion;



public record DistrictResponseDto(
        Long id,
        String name,
        GhanaRegion region
) {
}
