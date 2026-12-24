package com.miniloan.security.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtTokenService jwtTokenService;
    @Mock MiniLoanUserPrincipal principal;
    @InjectMocks AuthenticationService authenticationService;

    @Test
    void normalizesEmailAndSubmitsCredentialsToAuthenticationManager() {
        Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                principal.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authenticated);
        when(jwtTokenService.generateAccessToken(principal)).thenReturn("signed-jwt");

        AuthenticationService.AuthenticatedSession result = authenticationService.authenticate(
                "  USER@Example.COM  ", "raw-password");

        ArgumentCaptor<Authentication> authenticationCaptor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(authenticationCaptor.capture());
        Authentication submitted = authenticationCaptor.getValue();
        assertTrue(submitted instanceof UsernamePasswordAuthenticationToken);
        assertEquals("user@example.com", submitted.getPrincipal());
        assertEquals("raw-password", submitted.getCredentials());
        assertFalse(submitted.isAuthenticated());
        assertSame(principal, result.principal());
        assertEquals("signed-jwt", result.accessToken());
        assertEquals(900, result.expiresIn());
        verify(jwtTokenService).generateAccessToken(principal);
    }
}
