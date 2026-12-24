package com.miniloan.security.application;

import com.miniloan.customer.application.CustomerLookup;
import com.miniloan.customer.application.CustomerProfileLookup;
import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserAccountCustomerProfileLookup implements CustomerProfileLookup {
    private final UserAccountRepository userAccountRepository;
    private final CustomerLookup customerLookup;

    public UserAccountCustomerProfileLookup(UserAccountRepository userAccountRepository, CustomerLookup customerLookup) {
        this.userAccountRepository = userAccountRepository;
        this.customerLookup = customerLookup;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findCustomerIdByUserId(UUID userId) {
        return userAccountRepository.findById(userId)
                .filter(account -> account.getRole() == UserAccount.Role.CUSTOMER)
                .map(UserAccount::getCustomerId)
                .filter(customerId -> customerId != null && customerLookup.existsById(customerId));
    }
}
