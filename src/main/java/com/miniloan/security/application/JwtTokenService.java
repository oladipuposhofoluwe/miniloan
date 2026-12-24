package com.miniloan.security.application;

import com.miniloan.security.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class JwtTokenService {
    public static final long ACCESS_TOKEN_LIFETIME_SECONDS = 900;
    private static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofSeconds(ACCESS_TOKEN_LIFETIME_SECONDS);

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Clock clock;

    public JwtTokenService(JwtEncoder jwtEncoder, @Value("${miniloan.jwt.issuer}") String issuer, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.clock = clock;
    }

    public String generateAccessToken(MiniLoanUserPrincipal principal) {
        Instant issuedAt = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(principal.getUserId().toString())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(ACCESS_TOKEN_LIFETIME))
                .claim("email", principal.getEmail())
                .claim("role", principal.getRole().name());

        if (principal.getRole() == UserAccount.Role.CUSTOMER) {
            if (principal.getCustomerId() == null) {
                throw new IllegalStateException("CUSTOMER account must have a customer ID");
            }
            claims.claim("customerId", principal.getCustomerId());
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
