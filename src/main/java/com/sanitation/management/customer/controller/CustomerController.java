package com.sanitation.management.customer.controller;

import com.sanitation.management.security.AuthenticatedAccount;
import com.sanitation.management.customer.dto.ChangeEmailRequest;
import com.sanitation.management.customer.dto.ChangePhoneRequest;
import com.sanitation.management.customer.dto.ContactChangeResponse;
import com.sanitation.management.customer.dto.CustomerProfileResponse;
import com.sanitation.management.customer.dto.UpdateNameRequest;
import com.sanitation.management.customer.dto.VerifyContactChangeRequest;
import com.sanitation.management.customer.entity.ContactType;
import com.sanitation.management.customer.service.CustomerProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// The customer is always the authenticated one (from the JWT); no customer id is ever accepted from the client.
@RestController
@RequestMapping("/api/v1/customers/me")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerProfileService profileService;

    @GetMapping
    public ResponseEntity<CustomerProfileResponse> me(@AuthenticationPrincipal AuthenticatedAccount account) {
        return ResponseEntity.ok(profileService.get(account.id()));
    }

    // First and last name change immediately
    @PatchMapping
    public ResponseEntity<CustomerProfileResponse> updateName(
            @AuthenticationPrincipal AuthenticatedAccount account, @Valid @RequestBody UpdateNameRequest body) {
        return ResponseEntity.ok(profileService.updateName(account.id(), body.firstName(), body.lastName()));
    }

    // ---- Email: send a code to the NEW address, then verify it ----

    @PostMapping("/email/change")
    public ResponseEntity<ContactChangeResponse> startEmailChange(
            @AuthenticationPrincipal AuthenticatedAccount account, @Valid @RequestBody ChangeEmailRequest body) {
        return ResponseEntity.ok(profileService.startEmailChange(account.id(), body.newEmail(), body.password()));
    }

    @PostMapping("/email/resend")
    public ResponseEntity<ContactChangeResponse> resendEmail(@AuthenticationPrincipal AuthenticatedAccount account) {
        return ResponseEntity.ok(profileService.resend(account.id(), ContactType.EMAIL));
    }

    @PostMapping("/email/verify")
    public ResponseEntity<CustomerProfileResponse> verifyEmail(
            @AuthenticationPrincipal AuthenticatedAccount account, @Valid @RequestBody VerifyContactChangeRequest body) {
        return ResponseEntity.ok(profileService.verify(account.id(), ContactType.EMAIL, body.otp()));
    }

    // ---- Phone: send an SMS code to the NEW number, then verify it ----

    @PostMapping("/phone/change")
    public ResponseEntity<ContactChangeResponse> startPhoneChange(
            @AuthenticationPrincipal AuthenticatedAccount account, @Valid @RequestBody ChangePhoneRequest body) {
        return ResponseEntity.ok(profileService.startPhoneChange(account.id(), body.newPhoneNumber(), body.password()));
    }

    @PostMapping("/phone/resend")
    public ResponseEntity<ContactChangeResponse> resendPhone(@AuthenticationPrincipal AuthenticatedAccount account) {
        return ResponseEntity.ok(profileService.resend(account.id(), ContactType.PHONE));
    }

    @PostMapping("/phone/verify")
    public ResponseEntity<CustomerProfileResponse> verifyPhone(
            @AuthenticationPrincipal AuthenticatedAccount account, @Valid @RequestBody VerifyContactChangeRequest body) {
        return ResponseEntity.ok(profileService.verify(account.id(), ContactType.PHONE, body.otp()));
    }
}
