package com.sanitation.management.admin.service;

import com.sanitation.management.admin.dto.CreateAdminRequest;
import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.auth.dto.AccountSummary;
import com.sanitation.management.common.exception.DuplicateResourceException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdministratorRepository administratorRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AccountSummary createAdmin(CreateAdminRequest request) {
        return AccountSummary.from(create(request.getFirstName(), request.getLastName(), request.getEmail(), request.getPassword()));
    }

    /** Shared by the endpoint and the startup seeder. */
    @Transactional
    public Administrator create(String firstName, String lastName, String email, String rawPassword) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (administratorRepository.existsByEmail(normalized)) {
            throw new DuplicateResourceException("An administrator with this email already exists");
        }
        Administrator admin = new Administrator();
        admin.setFirstName(firstName.trim());
        admin.setLastName(lastName.trim());
        admin.setEmail(normalized);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setActive(true);
        return administratorRepository.save(admin);
    }
}
