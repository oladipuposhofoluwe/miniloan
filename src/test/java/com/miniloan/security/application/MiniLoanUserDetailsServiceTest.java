package com.miniloan.security.application;

import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MiniLoanUserDetailsServiceTest {
    @Mock UserAccountRepository userAccountRepository;
    @InjectMocks MiniLoanUserDetailsService userDetailsService;

    @Test
    void normalizesEmailAndLoadsCustomerPrincipalWithCustomerAuthority() {
        UUID userId = UUID.randomUUID();
        UserAccount account = account(userId, "customer@example.com", UserAccount.Role.CUSTOMER, 42L, true);
        when(userAccountRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(account));

        MiniLoanUserPrincipal principal = (MiniLoanUserPrincipal)userDetailsService.loadUserByUsername("  CUSTOMER@Example.COM  ");

        verify(userAccountRepository).findByEmail("customer@example.com");
        assertEquals(userId, principal.getUserId());
        assertEquals("customer@example.com", principal.getEmail());
        assertEquals(Long.valueOf(42L), principal.getCustomerId());
        assertEquals(Set.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), principal.getAuthorities());
        assertTrue(principal.isEnabled());
    }

    @Test
    void mapsAdminRoleAndPreservesDisabledStatus() {
        UserAccount account = account(UUID.randomUUID(), "admin@example.com", UserAccount.Role.ADMIN, null, false);
        when(userAccountRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(account));

        MiniLoanUserPrincipal principal = (MiniLoanUserPrincipal) userDetailsService
                .loadUserByUsername("ADMIN@example.com");

        assertEquals(UserAccount.Role.ADMIN, principal.getRole());
        assertNull(principal.getCustomerId());
        assertEquals(Set.of(new SimpleGrantedAuthority("ROLE_ADMIN")), principal.getAuthorities());
        assertFalse(principal.isEnabled());
    }

    @Test
    void throwsUsernameNotFoundWhenAccountDoesNotExist() {
        when(userAccountRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(" Missing@Example.com "));

        assertEquals("User account not found", exception.getMessage());
        verify(userAccountRepository).findByEmail("missing@example.com");
    }

    private UserAccount account(UUID id, String email, UserAccount.Role role, Long customerId, boolean enabled) {
        UserAccount account = org.mockito.Mockito.mock(UserAccount.class);
        when(account.getId()).thenReturn(id);
        when(account.getEmail()).thenReturn(email);
        when(account.getPasswordHash()).thenReturn("bcrypt-hash");
        when(account.getRole()).thenReturn(role);
        when(account.getCustomerId()).thenReturn(customerId);
        when(account.isEnabled()).thenReturn(enabled);
        return account;
    }
}
