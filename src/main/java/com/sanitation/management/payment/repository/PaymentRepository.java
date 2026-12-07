package com.sanitation.management.payment.repository;

import com.sanitation.management.payment.entity.Payment;
import com.sanitation.management.payment.entity.PaymentInitializationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReference(String reference);

    @Query("""
    SELECT p
    FROM Payment p
    WHERE p.paymentInitializationStatus = :status
    """)
    List<Payment> findAllByPaymentInitializationStatus(
            @Param("status") PaymentInitializationStatus status
    );

    Optional<Payment> findByReferenceAndCustomerId(String reference, Long customerId);
}