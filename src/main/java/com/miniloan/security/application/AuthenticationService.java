package com.miniloan.security.application;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthenticationService {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    public AuthenticationService(AuthenticationManager authenticationManager, JwtTokenService jwtTokenService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
    }

    public AuthenticatedSession authenticate(String emailAddress, String password) {
        String email = emailAddress.trim().toLowerCase(Locale.ROOT);
        var authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        MiniLoanUserPrincipal principal = (MiniLoanUserPrincipal) authentication.getPrincipal();
        String accessToken = jwtTokenService.generateAccessToken(principal);
        return new AuthenticatedSession(principal, accessToken, JwtTokenService.ACCESS_TOKEN_LIFETIME_SECONDS);
    }

    public record AuthenticatedSession(MiniLoanUserPrincipal principal, String accessToken, long expiresIn) {}
}
