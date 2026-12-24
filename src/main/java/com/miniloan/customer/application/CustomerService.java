package com.miniloan.customer.application;

import com.miniloan.common.api.ConflictException;
import com.miniloan.customer.domain.Customer;
import com.miniloan.customer.persistence.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CustomerService implements CustomerLookup {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return customerRepository.existsById(id);
    }

    @Transactional
    public Customer create(String fullName, String emailAddress, String phoneNumber) {
        String email = emailAddress.trim().toLowerCase(Locale.ROOT);
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A customer with this email already exists");
        }
        return customerRepository.save(new Customer(fullName.trim(), email, phoneNumber.trim()));
    }
}
