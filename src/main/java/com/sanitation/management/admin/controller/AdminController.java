package com.sanitation.management.admin.controller;

import com.sanitation.management.admin.dto.CreateAdminRequest;
import com.sanitation.management.admin.service.AdminService;
import com.sanitation.management.auth.dto.AccountSummary;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@NullMarked
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @PostMapping("/administrators")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AccountSummary> createAdmin(
            @Valid @RequestBody CreateAdminRequest request)
    {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createAdmin(request));
    }
}
