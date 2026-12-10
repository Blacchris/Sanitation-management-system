package com.sanitation.management.service_request.repository;

import com.sanitation.management.service_request.entity.GhanaDistrict;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@NullMarked
@Repository
public interface GhanaDistrictRepository
        extends JpaRepository<GhanaDistrict, Long> {

    List<GhanaDistrict> findByRegionId(Long regionId);

    List<GhanaDistrict> findByRegionIdOrderByNameAsc(Long regionId);   // add this

    Optional<GhanaDistrict> findByNameAndRegionId(String name, Long regionId);
}