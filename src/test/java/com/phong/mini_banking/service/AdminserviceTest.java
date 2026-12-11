package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import com.phong.mini_banking.entity.Admin;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.repository.Adminrepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminserviceTest {
    @Test
    void activeStaffCanAuthenticateWithoutCustomerAccountManagementPermission() {
        Adminrepository repository = org.mockito.Mockito.mock(Adminrepository.class);
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        SessionRegistry sessionRegistry = org.mockito.Mockito.mock(SessionRegistry.class);
        Admin staff = new Admin();
        staff.setEmail("staff@example.com");
        staff.setPassword("encoded-password");
        staff.setRole(Role.STAFF);
        staff.setStatus("ACTIVE");
        staff.setCanManageCustomerAccounts(false);
        when(repository.findByEmail("staff@example.com")).thenReturn(Optional.of(staff));

        UserDetails user = new Adminservice(repository, passwordEncoder, sessionRegistry)
                .loadUserByUsername("staff@example.com");

        assertTrue(user.isEnabled());
    }

    @Test
    void changingStaffPermissionExpiresItsActiveSessions() {
        Adminrepository repository = mock(Adminrepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        SessionRegistry sessionRegistry = mock(SessionRegistry.class);
        Admin staff = new Admin();
        staff.setEmail("staff@example.com");
        staff.setRole(Role.STAFF);
        staff.setCanManageCustomerAccounts(false);
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("staff@example.com").password("encoded").authorities("ROLE_STAFF").build();
        SessionInformation session = mock(SessionInformation.class);
        when(repository.findById(7L)).thenReturn(Optional.of(staff));
        when(repository.saveAndFlush(staff)).thenReturn(staff);
        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(principal));
        when(sessionRegistry.getAllSessions(principal, false)).thenReturn(List.of(session));

        new Adminservice(repository, passwordEncoder, sessionRegistry)
                .toggleCustomerAccountPermission(7L);

        verify(session).expireNow();
        assertTrue(staff.isCanManageCustomerAccounts());
    }
}
