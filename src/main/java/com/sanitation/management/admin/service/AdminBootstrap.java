package com.sanitation.management.admin.service;

import com.sanitation.management.admin.repository.AdministratorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrap implements ApplicationRunner {

    private final AdministratorRepository administratorRepository;
    private final AdminService adminService;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Value("${app.bootstrap-admin.first-name:Admin}")
    private String firstName;

    @Value("${app.bootstrap-admin.last-name:User}")
    private String lastName;

    @Override
    public void run(ApplicationArguments args) {
        if (administratorRepository.count() > 0) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("No administrator exists and app.bootstrap-admin.email/password are not set");
            return;
        }
        adminService.create(firstName, lastName, email, password);
        log.info("Created initial administrator {}", email);
    }
}
