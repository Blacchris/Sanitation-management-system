package com.sanitation.management.customer.dto;

import com.sanitation.management.customer.entity.Customer;

public record CustomerProfileResponse(Long id, String firstName, String lastName, String email, String phoneNumber) {

    public static CustomerProfileResponse from(Customer c) {
        return new CustomerProfileResponse(c.getId(), c.getFirstName(), c.getLastName(), c.getEmail(), c.getPhoneNumber());
    }
}
