package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.phong.mini_banking.entity.transaction;
import com.phong.mini_banking.repository.BankAccountRepository;
import com.phong.mini_banking.repository.TransactionRepository;
import com.phong.mini_banking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class TransactionServiceTest {
    @Test
    void transactionOutsideAccountScopeIsNotFound() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        when(transactionRepository.findByIdAndAccountId(45L, 12L)).thenReturn(Optional.empty());

        TransactionService service = new TransactionService(
                transactionRepository,
                mock(BankAccountRepository.class),
                mock(UserRepository.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getTransactionById(45L, 12L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(transactionRepository).findByIdAndAccountId(45L, 12L);
        verify(transactionRepository, never()).findById(45L);
    }
}
