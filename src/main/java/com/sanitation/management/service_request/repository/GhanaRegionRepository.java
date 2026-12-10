package com.sanitation.management.service_request.repository;

import com.sanitation.management.service_request.entity.GhanaRegion;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@NullMarked
@Repository
public interface GhanaRegionRepository
        extends JpaRepository<GhanaRegion, Long> {

    Optional<GhanaRegion> findByName(String name);
}
