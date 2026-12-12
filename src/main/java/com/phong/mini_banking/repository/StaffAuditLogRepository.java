package com.phong.mini_banking.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phong.mini_banking.entity.StaffAuditLog;

public interface StaffAuditLogRepository extends JpaRepository<StaffAuditLog, Long> {
}
