package com.miniloan.security.application;

import com.miniloan.common.api.ConflictException;
import com.miniloan.customer.application.CustomerService;
import com.miniloan.customer.domain.Customer;
import com.miniloan.security.api.RegistrationResponse;
import com.miniloan.security.domain.UserAccount;
import com.miniloan.security.persistence.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    @Mock CustomerService customerService;
    @Mock UserAccountRepository userAccountRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks RegistrationService registrationService;

    @Test
    void registersCustomerAndSavesEncodedCustomerAccountInOrder() {
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(customer.getId()).thenReturn(42L);
        when(userAccountRepository.existsByEmail("ada@example.com")).thenReturn(false);
        when(customerService.create("Ada Lovelace", "ada@example.com", "+2348000000000"))
                .thenReturn(customer);
        when(passwordEncoder.encode("raw-password")).thenReturn("bcrypt-hash");
        when(userAccountRepository.save(any(UserAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserAccount result = registrationService.register("Ada Lovelace", "Ada@Example.com",
                "+2348000000000", "raw-password");

        InOrder order = inOrder(userAccountRepository, customerService, passwordEncoder);
        order.verify(userAccountRepository).existsByEmail("ada@example.com");
        order.verify(customerService).create("Ada Lovelace", "ada@example.com", "+2348000000000");
        order.verify(passwordEncoder).encode("raw-password");
        ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
        order.verify(userAccountRepository).save(accountCaptor.capture());

        UserAccount savedAccount = accountCaptor.getValue();
        assertEquals(UserAccount.Role.CUSTOMER, savedAccount.getRole());
        assertEquals(Long.valueOf(42L), savedAccount.getCustomerId());
        assertEquals("ada@example.com", savedAccount.getEmail());
        assertEquals("bcrypt-hash", savedAccount.getPasswordHash());
        assertEquals(savedAccount, result);
    }

    @Test
    void normalizesEmailBeforeDuplicateLookup() {
        when(userAccountRepository.existsByEmail("ada@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> registrationService.register("Ada Lovelace",
                "  ADA@Example.COM  ", "+2348000000000", "raw-password"));

        verify(userAccountRepository).existsByEmail("ada@example.com");
        verify(customerService, never()).create(any(), any(), any());
    }

    @Test
    void duplicateEmailThrowsConflictWithoutCreatingCustomerOrEncodingPassword() {
        when(userAccountRepository.existsByEmail("ada@example.com")).thenReturn(true);

        ConflictException exception = assertThrows(ConflictException.class,
                () -> registrationService.register("Ada Lovelace", "ada@example.com",
                        "+2348000000000", "raw-password"));

        assertEquals("A user account with this email already exists", exception.getMessage());
        verify(customerService, never()).create(any(), any(), any());
        verify(passwordEncoder, never()).encode(any());
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void registrationResponseContainsExpectedAccountAndCustomerInformation() {
        UUID userId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-01-01T12:00:00Z");
        UserAccount account = org.mockito.Mockito.mock(UserAccount.class);
        when(account.getId()).thenReturn(userId);
        when(account.getCustomerId()).thenReturn(42L);
        when(account.getEmail()).thenReturn("ada@example.com");
        when(account.getRole()).thenReturn(UserAccount.Role.CUSTOMER);
        when(account.isEnabled()).thenReturn(true);
        when(account.getCreatedAt()).thenReturn(createdAt);

        RegistrationResponse response = RegistrationResponse.from(account);

        assertEquals(new RegistrationResponse(userId, 42L, "ada@example.com", UserAccount.Role.CUSTOMER,
                true, createdAt), response);
    }
}
