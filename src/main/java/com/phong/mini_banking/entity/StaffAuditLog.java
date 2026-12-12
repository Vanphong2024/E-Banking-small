package com.phong.mini_banking.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "staff_audit_logs")
public class StaffAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "performed_by", nullable = false, length = 255)
    private String performedBy;

    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "old_value", nullable = false, length = 50)
    private String oldValue;

    @Column(name = "new_value", nullable = false, length = 50)
    private String newValue;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected StaffAuditLog() {
    }

    public StaffAuditLog(Long staffId, String performedBy, String action, String oldValue, String newValue) {
        this.staffId = staffId;
        this.performedBy = performedBy;
        this.action = action;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
