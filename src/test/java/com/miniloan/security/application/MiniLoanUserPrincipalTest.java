package com.miniloan.security.application;

import com.miniloan.security.domain.UserAccount;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MiniLoanUserPrincipalTest {
    @Test
    void exposesCustomerAccountDetailsAndCustomerAuthority() {
        UUID userId = UUID.randomUUID();
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(userId);
        when(account.getEmail()).thenReturn("customer@example.com");
        when(account.getPasswordHash()).thenReturn("bcrypt-hash");
        when(account.getRole()).thenReturn(UserAccount.Role.CUSTOMER);
        when(account.getCustomerId()).thenReturn(42L);
        when(account.isEnabled()).thenReturn(true);

        MiniLoanUserPrincipal principal = new MiniLoanUserPrincipal(account);

        assertEquals(userId, principal.getUserId());
        assertEquals("customer@example.com", principal.getEmail());
        assertEquals("customer@example.com", principal.getUsername());
        assertEquals("bcrypt-hash", principal.getPassword());
        assertEquals("bcrypt-hash", principal.getPasswordHash());
        assertEquals(UserAccount.Role.CUSTOMER, principal.getRole());
        assertEquals(Long.valueOf(42L), principal.getCustomerId());
        assertEquals(Set.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), principal.getAuthorities());
        assertTrue(principal.isEnabled());
        assertTrue(principal.isAccountNonExpired());
        assertTrue(principal.isAccountNonLocked());
        assertTrue(principal.isCredentialsNonExpired());
    }

    @Test
    void preservesDisabledAdminAccountWithNoCustomerId() {
        UserAccount account = mock(UserAccount.class);
        when(account.getEmail()).thenReturn("admin@example.com");
        when(account.getPasswordHash()).thenReturn("bcrypt-hash");
        when(account.getRole()).thenReturn(UserAccount.Role.ADMIN);
        when(account.getCustomerId()).thenReturn(null);
        when(account.isEnabled()).thenReturn(false);

        MiniLoanUserPrincipal principal = new MiniLoanUserPrincipal(account);

        assertEquals(UserAccount.Role.ADMIN, principal.getRole());
        assertNull(principal.getCustomerId());
        assertEquals(Set.of(new SimpleGrantedAuthority("ROLE_ADMIN")), principal.getAuthorities());
        assertFalse(principal.isEnabled());
    }
}
