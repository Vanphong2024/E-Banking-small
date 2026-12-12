package com.phong.mini_banking.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TransferRateLimiterTest {
    @Test
    void enforcesConfiguredLimitPerAccount() {
        TransferRateLimiter limiter = new TransferRateLimiter(2, 60);

        limiter.recordAttempt(11L);
        limiter.recordAttempt(11L);

        assertThrows(TransferRateLimitException.class, () -> limiter.recordAttempt(11L));
        assertDoesNotThrow(() -> limiter.recordAttempt(12L));
    }

    @Test
    void rejectsNonPositiveConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new TransferRateLimiter(0, 60));
        assertThrows(IllegalArgumentException.class, () -> new TransferRateLimiter(5, 0));
    }
}
