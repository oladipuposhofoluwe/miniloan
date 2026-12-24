package com.miniloan.customer.application;

import java.util.Optional;
import java.util.UUID;

public interface CustomerProfileLookup {
    Optional<Long> findCustomerIdByUserId(UUID userId);
}
