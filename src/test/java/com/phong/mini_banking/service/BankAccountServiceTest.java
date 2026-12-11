package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import com.phong.mini_banking.entity.BankAccount;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.repository.BankAccountRepository;
import com.phong.mini_banking.repository.UserRepository;
import org.junit.jupiter.api.Test;

class BankAccountServiceTest {
    @Test
    void openingAccountSetsFinancialFieldsOnServer() {
        BankAccountRepository bankAccountRepository = org.mockito.Mockito.mock(BankAccountRepository.class);
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        User customer = new User();
        customer.setUserId(12L);
        customer.setRole(Role.CUSTOMER);
        when(userRepository.findLockedById(12L)).thenReturn(Optional.of(customer));
        when(bankAccountRepository.findByUser(customer)).thenReturn(Optional.empty());
        when(bankAccountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(bankAccountRepository.saveAndFlush(any(BankAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BankAccount account = new BankAccountService(bankAccountRepository, userRepository)
                .openAccountForUserId(12L);

        assertNotNull(account.getAccountNumber());
        assertEquals(customer, account.getUser());
        assertEquals(BigDecimal.ZERO, account.getBalance());
        assertEquals("ACTIVE", account.getStatus());
    }
}
