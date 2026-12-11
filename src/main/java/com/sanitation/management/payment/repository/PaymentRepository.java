package com.sanitation.management.payment.repository;

import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import com.sanitation.management.payment.entity.PaymentStatus;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@NullMarked
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"customer", "serviceRequest", "serviceQuotation"})
    Optional<Payment> findByReference(String reference);

    //TODO investigate why the derived method is like this
    boolean existsByCustomer_IdAndServiceRequest_IdAndPaymentStatusIn(
            Long customerId,
            Long serviceRequestId,
            Collection<PaymentStatus> statuses
    );

    @EntityGraph(attributePaths = {"customer"})
    @Query("""
    SELECT p
    FROM Payment p
    WHERE p.paymentInitializationStatus = :status
    """)
    List<Payment> findAllByPaymentInitializationStatus(
            @Param("status") PaymentInitializationStatus status
    );

    Optional<Payment> findByReferenceAndCustomerId(String reference, Long customerId);

    /**
     * Row lock (SELECT ... FOR UPDATE). The webhook and a verify call can arrive at the same moment for the same
     * payment; whoever locks first settles it, the other waits and then sees the final state.
     * Deliberately no @EntityGraph: locking a joined query is rejected by some databases.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.reference = :reference")
    Optional<Payment> lockByReference(@Param("reference") String reference);

    Optional<Payment> findFirstByCustomer_IdAndServiceRequest_IdAndPaymentStatusOrderByCreatedAtDesc(
            Long customerId,
            Long serviceRequestId,
            PaymentStatus status
    );
}