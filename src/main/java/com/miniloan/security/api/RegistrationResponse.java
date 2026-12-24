package com.miniloan.security.api;

import com.miniloan.security.domain.UserAccount;

import java.time.Instant;
import java.util.UUID;

public record RegistrationResponse(UUID userId, Long customerId, String email, UserAccount.Role role,
                                   boolean enabled, Instant createdAt) {
    public static RegistrationResponse from(UserAccount account) {
        return new RegistrationResponse(account.getId(), account.getCustomerId(), account.getEmail(),
                account.getRole(), account.isEnabled(), account.getCreatedAt());
    }
}
