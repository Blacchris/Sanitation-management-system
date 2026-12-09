package com.sanitation.management.service_request.dto;


import lombok.Getter;

@Getter
public record RegionOptionDto(
        Long id,
        String name
) {
}