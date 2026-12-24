package com.miniloan.security.application;

import com.miniloan.security.api.LoginResponse;
import com.miniloan.security.domain.UserAccount;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtTokenServiceTest {
    private static final Instant ISSUED_AT = Instant.now().minusSeconds(3).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    private static final byte[] SECRET_BYTES = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);

    private JwtTokenService jwtTokenService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        SecretKey key = new SecretKeySpec(SECRET_BYTES, "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        jwtDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        jwtTokenService = new JwtTokenService(encoder, "miniloan-api", Clock.fixed(ISSUED_AT, ZoneOffset.UTC));
    }

    @Test
    void signsCustomerTokenWithExpectedIdentityClaimsAndLifetime() {
        UUID userId = UUID.randomUUID();
        MiniLoanUserPrincipal principal = principal(userId, UserAccount.Role.CUSTOMER, 42L);

        String token = jwtTokenService.generateAccessToken(principal);
        Jwt decoded = jwtDecoder.decode(token);

        assertEquals("HS256", decoded.getHeaders().get("alg"));
        assertEquals("miniloan-api", decoded.getClaim("iss"));
        assertEquals(userId.toString(), decoded.getSubject());
        assertEquals("customer@example.com", decoded.getClaimAsString("email"));
        assertEquals("CUSTOMER", decoded.getClaimAsString("role"));
        Object customerIdClaim = decoded.getClaim("customerId");
        assertTrue(customerIdClaim instanceof Number);
        assertEquals(42L, ((Number) customerIdClaim).longValue());
        assertEquals(ISSUED_AT, decoded.getIssuedAt());
        assertEquals(ISSUED_AT.plusSeconds(900), decoded.getExpiresAt());
        assertFalse(decoded.getClaims().containsKey("password"));
        assertFalse(decoded.getClaims().containsKey("passwordHash"));
    }

    @Test
    void adminTokenDoesNotContainCustomerId() {
        MiniLoanUserPrincipal principal = principal(UUID.randomUUID(), UserAccount.Role.ADMIN, null);

        Jwt decoded = jwtDecoder.decode(jwtTokenService.generateAccessToken(principal));

        assertEquals("ADMIN", decoded.getClaimAsString("role"));
        assertFalse(decoded.getClaims().containsKey("customerId"));
    }

    @Test
    void loginResponseContainsBearerTokenAndSafeAccountInformation() {
        UUID userId = UUID.randomUUID();
        MiniLoanUserPrincipal principal = principal(userId, UserAccount.Role.CUSTOMER, 42L);
        String token = jwtTokenService.generateAccessToken(principal);
        AuthenticationService.AuthenticatedSession session = new AuthenticationService.AuthenticatedSession(
                principal, token, JwtTokenService.ACCESS_TOKEN_LIFETIME_SECONDS);

        LoginResponse response = LoginResponse.from(session);

        assertEquals(token, response.accessToken());
        assertNotNull(response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900, response.expiresIn());
        assertEquals(userId, response.userId());
        assertEquals("customer@example.com", response.email());
        assertEquals(UserAccount.Role.CUSTOMER, response.role());
        assertEquals(Long.valueOf(42L), response.customerId());
        assertFalse(response.toString().contains("passwordHash"));
        assertFalse(response.toString().contains("password"));
    }

    private MiniLoanUserPrincipal principal(UUID id, UserAccount.Role role, Long customerId) {
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(id);
        when(account.getEmail()).thenReturn(role == UserAccount.Role.ADMIN ? "admin@example.com" : "customer@example.com");
        when(account.getPasswordHash()).thenReturn("stored-bcrypt-hash");
        when(account.getRole()).thenReturn(role);
        when(account.getCustomerId()).thenReturn(customerId);
        when(account.isEnabled()).thenReturn(true);
        return new MiniLoanUserPrincipal(account);
    }
}
