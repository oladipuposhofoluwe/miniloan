package com.miniloan.customer.api;

import com.miniloan.customer.domain.Customer;

import java.time.Instant;

public record CustomerResponse(Long id, String fullName, String email, String phoneNumber, Instant createdAt) {
    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFullName(), customer.getEmail(),
                customer.getPhoneNumber(), customer.getCreatedAt());
    }
}
