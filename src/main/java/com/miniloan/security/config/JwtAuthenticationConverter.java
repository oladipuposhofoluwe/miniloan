package com.miniloan.security.config;

import com.miniloan.security.application.AuthenticatedUserPrincipal;
import com.miniloan.security.domain.UserAccount;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID userId;
        try {
            String subject = requiredText(jwt.getSubject(), "sub");
            userId = UUID.fromString(subject);
            if (!userId.toString().equalsIgnoreCase(subject)) {
                throw new JwtException("JWT contains an invalid subject");
            }
        } catch (IllegalArgumentException exception) {
            throw new JwtException("JWT contains an invalid subject");
        }

        String email = requiredStringClaim(jwt, "email");
        UserAccount.Role role;
        try {
            role = UserAccount.Role.valueOf(requiredStringClaim(jwt, "role"));
        } catch (IllegalArgumentException exception) {
            throw new JwtException("JWT contains an invalid role");
        }

        Long customerId = null;
        if (role == UserAccount.Role.CUSTOMER) {
            customerId = customerId(jwt.getClaim("customerId"));
        }

        AuthenticatedUserPrincipal principal = new AuthenticatedUserPrincipal(userId, email, role, customerId);
        return new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }

    private static Long customerId(Object value) {
        if (!(value instanceof Number number)) {
            throw new JwtException("JWT contains an invalid customer ID");
        }
        try {
            long id = new BigDecimal(number.toString()).longValueExact();
            if (id <= 0) {
                throw new JwtException("JWT contains an invalid customer ID");
            }
            return id;
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new JwtException("JWT contains an invalid customer ID");
        }
    }

    private static String requiredText(String value, String claim) {
        if (value == null || value.isBlank()) {
            throw new JwtException("JWT is missing a required " + claim + " claim");
        }
        return value;
    }

    private static String requiredStringClaim(Jwt jwt, String claim) {
        Object value = jwt.getClaim(claim);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new JwtException("JWT is missing a valid " + claim + " claim");
        }
        return text;
    }
}
