package com.sanitation.management.payment.controller;


import com.sanitation.management.payment.dto.InitiatePaymentResponse;
import com.sanitation.management.payment.dto.PaymentRequestDTO;
import com.sanitation.management.payment.dto.PaymentStatusResponse;
import com.sanitation.management.payment.service.PaymentService;
import com.sanitation.management.security.AuthenticatedAccount;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;



@NullMarked
@RestController
@RequestMapping(path = "/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping(path = "/initiate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<InitiatePaymentResponse> initiatePayment(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @Valid @RequestBody PaymentRequestDTO req
            ) {
        Long customerId = account.id();
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(paymentService.initiatePayment(customerId, req));
    }

    @GetMapping(path = "/{reference}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<PaymentStatusResponse> status(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @PathVariable String reference
    ) {
        Long customerId = account.id();
        return ResponseEntity.status(HttpStatus.OK)
                .body(paymentService.paymentStatus(customerId, reference));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "x-paystack-signature", required = false) String signature) {
        paymentService.handleWebhook(rawBody, signature);
        return ResponseEntity.ok().build();
    }
}
