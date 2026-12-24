package com.miniloan.security.application;

import com.miniloan.common.api.ConflictException;
import com.miniloan.customer.application.CustomerService;
import com.miniloan.customer.domain.Customer;
import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistrationService {
    private final CustomerService customerService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(CustomerService customerService, UserAccountRepository userAccountRepository,
                               PasswordEncoder passwordEncoder) {
        this.customerService = customerService;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount register(String fullName, String emailAddress, String phoneNumber, String password) {
        String email = emailAddress.trim().toLowerCase(Locale.ROOT);
        if (userAccountRepository.existsByEmail(email)) {
            throw new ConflictException("A user account with this email already exists");
        }

        Customer customer = customerService.create(fullName, email, phoneNumber);
        UserAccount account = new UserAccount(email, passwordEncoder.encode(password),
                UserAccount.Role.CUSTOMER, customer.getId());
        return userAccountRepository.save(account);
    }
}
