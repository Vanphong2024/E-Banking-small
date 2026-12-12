package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.phong.mini_banking.dto.CustomerCreateRequest;
import com.phong.mini_banking.dto.CustomerUpdateRequest;
import com.phong.mini_banking.dto.CustomerResponse;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserServiceTest {
    @Test
    void createUserBuildsCustomerWithServerManagedFields() {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        when(userRepository.findByNormalizedEmail("customer@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("customer")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret")).thenReturn("encoded-secret");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerCreateRequest request = new CustomerCreateRequest();
        request.setUsername("customer");
        request.setFullName("Test Customer");
        request.setEmail(" Customer@Example.com ");
        request.setPassword("secret");

        CustomerResponse created = new UserService(userRepository, passwordEncoder).createUser(request);

        assertNull(created.getUserId());
        assertEquals("customer", created.getUsername());
        assertEquals("customer@example.com", created.getEmail());
        verify(userRepository).saveAndFlush(argThat(user -> user.getRole() == Role.CUSTOMER
                && "encoded-secret".equals(user.getPassword())));
    }

    @Test
    void duplicateUsernameIsRejectedBeforePasswordEncodingOrSaving() {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        when(userRepository.findByNormalizedEmail("customer@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("taken")).thenReturn(Optional.of(new User()));

        CustomerCreateRequest request = new CustomerCreateRequest();
        request.setUsername("taken");
        request.setFullName("Test Customer");
        request.setEmail("customer@example.com");
        request.setPassword("secret");

        assertThrows(IllegalArgumentException.class,
                () -> new UserService(userRepository, passwordEncoder).createUser(request));

        verify(userRepository, never()).saveAndFlush(any(User.class));
        verify(passwordEncoder, never()).encode("secret");
    }

    @Test
    void updatingProfilePreservesExistingEncodedPassword() {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        User existing = new User();
        existing.setUserId(4L);
        existing.setPassword("$2a$existing-encoded");
        User submitted = new User();
        submitted.setUserId(4L);
        submitted.setPassword("$2a$existing-encoded");
        submitted.setUsername("customer");
        submitted.setFullName("Updated Name");
        submitted.setEmail("customer@example.com");
        when(userRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        CustomerUpdateRequest request = new CustomerUpdateRequest();
        request.setUsername("customer");
        request.setFullName("Updated Name");
        request.setEmail("customer@example.com");
        when(userRepository.findByUsername("customer")).thenReturn(Optional.of(existing));
        when(userRepository.findByNormalizedEmail("customer@example.com")).thenReturn(Optional.of(existing));

        CustomerResponse updated = new UserService(userRepository, passwordEncoder).updateUser(4L, request);

        assertEquals("Updated Name", updated.getFullName());
        assertEquals("$2a$existing-encoded", existing.getPassword());
        verify(passwordEncoder, never()).encode(any(String.class));
    }
}
