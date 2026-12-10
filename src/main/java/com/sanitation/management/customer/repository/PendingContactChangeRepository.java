package com.sanitation.management.customer.repository;

import com.sanitation.management.auth.entity.DeliveryStatus;
import com.sanitation.management.customer.entity.ContactType;
import com.sanitation.management.customer.entity.PendingContactChange;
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
public interface PendingContactChangeRepository extends JpaRepository<PendingContactChange, Long> {

    Optional<PendingContactChange> findByCustomer_IdAndContactType(Long customerId, ContactType contactType);

    List<PendingContactChange> findTop50ByDeliveryStatusOrderByCreatedAtAsc(DeliveryStatus status);

    // Targeted UPDATE (same reason as for pending registrations): affects 0 rows if the change was verified meanwhile.
    @Modifying
    @Transactional
    @Query("update PendingContactChange p set p.deliveryStatus = :status where p.id = :id")
    int updateDeliveryStatus(@Param("id") Long id, @Param("status") DeliveryStatus status);
}
