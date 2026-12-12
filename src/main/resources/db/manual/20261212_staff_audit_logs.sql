-- Back up the database before applying this migration.
CREATE TABLE IF NOT EXISTS staff_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    staff_id BIGINT NOT NULL,
    performed_by VARCHAR(255) NOT NULL,
    action VARCHAR(50) NOT NULL,
    old_value VARCHAR(50) NOT NULL,
    new_value VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_staff_audit_logs_staff_created (staff_id, created_at)
);
