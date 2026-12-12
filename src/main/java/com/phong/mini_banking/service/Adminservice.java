package com.phong.mini_banking.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.phong.mini_banking.entity.Admin;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.repository.Adminrepository;
import com.phong.mini_banking.repository.StaffAuditLogRepository;
import com.phong.mini_banking.entity.StaffAuditLog;
import com.phong.mini_banking.util.EmailNormalizer;
import java.util.List;

@Service 
public class Adminservice implements UserDetailsService {
    // Implement các phương thức của UserService nếu cần thiết
    
private final Adminrepository adminRepository;
    private final PasswordEncoder passwordEncoder;
private final SessionRegistry sessionRegistry;
private final StaffAuditLogRepository staffAuditLogRepository;

public Adminservice(Adminrepository adminRepository, PasswordEncoder passwordEncoder,
                    SessionRegistry sessionRegistry, StaffAuditLogRepository staffAuditLogRepository) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    this.sessionRegistry = sessionRegistry;
    this.staffAuditLogRepository = staffAuditLogRepository;
    }

    public List<Admin> getStaff() {
        return adminRepository.findByRole(Role.STAFF);
    }

    public long getStaffCount() {
        return adminRepository.countByRole(Role.STAFF);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Admin createStaff(String fullName, String email, String password) {
        if (fullName == null || fullName.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin Staff");
        }
        fullName = fullName.strip();
        email = EmailNormalizer.normalize(email);
        if (fullName.length() > 100 || email.length() > 255 || password.length() > 72) {
            throw new IllegalArgumentException("Thông tin Staff vượt quá độ dài cho phép.");
        }

        if (adminRepository.findByNormalizedEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email Staff đã tồn tại");
        }

        Admin staff = new Admin();
        staff.setFullName(fullName);
        staff.setEmail(email);
        staff.setPassword(passwordEncoder.encode(password));
        staff.setRole(Role.STAFF);
        staff.setStatus("ACTIVE");
        staff.setCanManageCustomerAccounts(false);
        try {
            return adminRepository.saveAndFlush(staff);
        } catch (DataAccessException exception) {
            throw new IllegalArgumentException(
                    "Không thể tạo Staff. Kiểm tra cấu trúc database hoặc email đã tồn tại.",
                    exception);
        }
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Admin toggleStaffStatus(Long staffId, String performedBy) {
        Admin staff = adminRepository.findById(staffId)
                .filter(account -> account.getRole() == Role.STAFF)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy Staff"));
        requireActor(performedBy);
        String oldStatus = staff.getStatus();
        staff.setStatus("ACTIVE".equals(staff.getStatus()) ? "LOCKED" : "ACTIVE");
        Admin updated = adminRepository.saveAndFlush(staff);
        staffAuditLogRepository.save(new StaffAuditLog(
                staffId, performedBy, "STATUS", oldStatus, updated.getStatus()));
        invalidateSessionsAfterCommit(updated.getEmail());
        return updated;
    }

    private void invalidateSessions(String email) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails userDetails
                    && email.equalsIgnoreCase(userDetails.getUsername())) {
                sessionRegistry.getAllSessions(principal, false)
                        .forEach(session -> session.expireNow());
            }
        }
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Admin toggleCustomerAccountPermission(Long staffId, String performedBy) {
        Admin staff = adminRepository.findById(staffId)
                .filter(account -> account.getRole() == Role.STAFF)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy Staff"));
        requireActor(performedBy);
        boolean oldPermission = staff.isCanManageCustomerAccounts();
        staff.setCanManageCustomerAccounts(!oldPermission);
        Admin updated = adminRepository.saveAndFlush(staff);
        staffAuditLogRepository.save(new StaffAuditLog(staffId, performedBy, "CUSTOMER_ACCOUNT_PERMISSION",
                Boolean.toString(oldPermission), Boolean.toString(updated.isCanManageCustomerAccounts())));
        invalidateSessionsAfterCommit(updated.getEmail());
        return updated;
    }

    private void requireActor(String performedBy) {
        if (performedBy == null || performedBy.isBlank()) {
            throw new IllegalArgumentException("Không xác định được Admin thực hiện.");
        }
    }

    private void invalidateSessionsAfterCommit(String email) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidateSessions(email);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                invalidateSessions(email);
            }
        });
    }

    // Thêm các phương thức để quản lý Admin nếu cần thiết
@Override 
   public  UserDetails loadUserByUsername(String email) 
   throws UsernameNotFoundException {
        String normalizedEmail;
        try {
            normalizedEmail = EmailNormalizer.normalize(email);
        } catch (IllegalArgumentException exception) {
            throw new UsernameNotFoundException("Admin or Staff not found");
        }
        Admin admin = adminRepository.findByNormalizedEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Admin not found with email: " + email));
 // 2. Kiểm tra Role
        if (admin.getRole() != Role.ADMIN && admin.getRole() != Role.STAFF) {
            throw new UsernameNotFoundException("Tài khoản không hợp lệ");
        }




        // 3. Chuyển Admin thành UserDetails
        return User.builder()
                .username(admin.getEmail())
                .password(admin.getPassword())
                .authorities(
                        "ROLE_" + admin.getRole().name(),
                        admin.isCanManageCustomerAccounts()
                                ? "STAFF_CUSTOMER_ACCOUNT"
                                : "STAFF_NO_CUSTOMER_ACCOUNT")
                .disabled(!"ACTIVE".equals(admin.getStatus()))
                .build();
    }


}