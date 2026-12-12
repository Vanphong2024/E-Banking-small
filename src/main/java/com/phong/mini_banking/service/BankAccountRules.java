package com.phong.mini_banking.service;

import java.math.BigDecimal;

import com.phong.mini_banking.entity.BankAccount;

final class BankAccountRules {
    static final String ACTIVE = "ACTIVE";
    static final String LOCKED = "LOCKED";
    static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999999.99");

    private BankAccountRules() {
    }

    static void requireActive(BankAccount account) {
        if (!ACTIVE.equals(account.getStatus())) {
            throw new IllegalArgumentException("Tài khoản đang bị khóa hoặc chưa hoạt động, không thể giao dịch.");
        }
    }

    static boolean isSupportedStatus(String status) {
        return ACTIVE.equals(status) || LOCKED.equals(status);
    }

    static void requireBalanceWithinLimit(BigDecimal balance) {
        if (balance.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Số dư tài khoản vượt hạn mức lưu trữ.");
        }
    }
}
