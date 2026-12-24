package com.miniloan.security.api;

import com.miniloan.security.application.AuthenticationService;
import com.miniloan.security.application.MiniLoanUserPrincipal;
import com.miniloan.security.domain.UserAccount;

import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UUID userId, String email,
                            UserAccount.Role role, Long customerId) {
    public static LoginResponse from(AuthenticationService.AuthenticatedSession session) {
        MiniLoanUserPrincipal principal = session.principal();
        return new LoginResponse(session.accessToken(), "Bearer", session.expiresIn(), principal.getUserId(),
                principal.getEmail(), principal.getRole(), principal.getCustomerId());
    }
}
