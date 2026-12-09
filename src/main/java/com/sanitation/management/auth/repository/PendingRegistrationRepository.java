package com.sanitation.management.auth.repository;

import com.sanitation.management.auth.entity.DeliveryStatus;
import com.sanitation.management.auth.entity.PendingRegistration;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@NullMarked
@Repository
public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {

    Optional<PendingRegistration> findByEmail(String email);

    List<PendingRegistration> findTop50ByDeliveryStatusOrderByCreatedAtAsc(DeliveryStatus status);

    // Targeted UPDATE instead of save(): if the customer verified (and the row was deleted) while a message
    // was in flight, this affects 0 rows instead of re-inserting the registration.
    @Modifying
    @Transactional
    @Query("update PendingRegistration p set p.deliveryStatus = :status where p.id = :id")
    int updateDeliveryStatus(@Param("id") Long id, @Param("status") DeliveryStatus status);
}
