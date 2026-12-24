package com.miniloan.security.application;

import com.miniloan.security.domain.UserAccount;

import java.util.UUID;

/** Safe identity made available to application code for bearer-token requests. */
public record AuthenticatedUserPrincipal(UUID userId, String email, UserAccount.Role role,
                                         Long customerId) {
}
