package com.sanitation.management.auth.dto;

import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.security.Role;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AccountSummary {

    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final Role role;

    public static AccountSummary from(Customer c) {
        return new AccountSummary(c.getId(), c.getFirstName(), c.getLastName(), c.getEmail(), Role.CUSTOMER);
    }

    public static AccountSummary from(Administrator a) {
        return new AccountSummary(a.getId(), a.getFirstName(), a.getLastName(), a.getEmail(), Role.ADMIN);
    }
}
