package com.miniloan.security.application;

import com.miniloan.customer.application.CustomerLookup;
import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountCustomerProfileLookupTest {
    @Mock UserAccountRepository userAccountRepository;
    @Mock CustomerLookup customerLookup;
    @InjectMocks UserAccountCustomerProfileLookup customerProfileLookup;

    @Test
    void returnsCustomerIdForCustomerWithExistingProfile() {
        UUID userId = UUID.randomUUID();
        UserAccount account = account(UserAccount.Role.CUSTOMER, 42L);
        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(customerLookup.existsById(42L)).thenReturn(true);

        assertEquals(Optional.of(42L), customerProfileLookup.findCustomerIdByUserId(userId));

        verify(userAccountRepository).findById(userId);
        verify(customerLookup).existsById(42L);
    }

    @Test
    void returnsEmptyWhenUserDoesNotExist() {
        UUID userId = UUID.randomUUID();
        when(userAccountRepository.findById(userId)).thenReturn(Optional.empty());

        assertTrue(customerProfileLookup.findCustomerIdByUserId(userId).isEmpty());

        verify(customerLookup, never()).existsById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsEmptyForAdminAccount() {
        UUID userId = UUID.randomUUID();
        UserAccount account = account(UserAccount.Role.ADMIN, null);
        when(userAccountRepository.findById(userId))
                .thenReturn(Optional.of(account));

        assertTrue(customerProfileLookup.findCustomerIdByUserId(userId).isEmpty());

        verify(customerLookup, never()).existsById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsEmptyForCustomerAccountWithNullCustomerId() {
        UUID userId = UUID.randomUUID();
        UserAccount account = account(UserAccount.Role.CUSTOMER, null);
        when(userAccountRepository.findById(userId))
                .thenReturn(Optional.of(account));

        assertTrue(customerProfileLookup.findCustomerIdByUserId(userId).isEmpty());

        verify(customerLookup, never()).existsById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsEmptyWhenCustomerProfileDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UserAccount account = account(UserAccount.Role.CUSTOMER, 42L);
        when(userAccountRepository.findById(userId))
                .thenReturn(Optional.of(account));
        when(customerLookup.existsById(42L)).thenReturn(false);

        assertTrue(customerProfileLookup.findCustomerIdByUserId(userId).isEmpty());

        verify(customerLookup).existsById(42L);
    }

    private UserAccount account(UserAccount.Role role, Long customerId) {
        UserAccount account = mock(UserAccount.class);
        when(account.getRole()).thenReturn(role);
        if (role == UserAccount.Role.CUSTOMER) {
            when(account.getCustomerId()).thenReturn(customerId);
        }
        return account;
    }
}
