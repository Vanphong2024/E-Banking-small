package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.phong.mini_banking.dto.CustomerCreateRequest;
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
        when(passwordEncoder.encode("secret")).thenReturn("encoded-secret");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerCreateRequest request = new CustomerCreateRequest();
        request.setUsername("customer");
        request.setFullName("Test Customer");
        request.setEmail(" Customer@Example.com ");
        request.setPassword("secret");

        User created = new UserService(userRepository, passwordEncoder).createUser(request);

        assertNull(created.getUserId());
        assertEquals(Role.CUSTOMER, created.getRole());
        assertEquals("customer@example.com", created.getEmail());
        assertEquals("encoded-secret", created.getPassword());
    }
}
