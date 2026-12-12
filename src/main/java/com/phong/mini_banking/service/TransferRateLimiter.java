package com.phong.mini_banking.service;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Map;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TransferRateLimiter {
    private final int maxTransfers;
    private final long windowSeconds;
    private final long windowNanos;
    private final Map<Long, ArrayDeque<Long>> attemptsByAccount = new HashMap<>();

    @Autowired
    public TransferRateLimiter(
            @Value("${banking.transfer.rate-limit.max:5}") int maxTransfers,
            @Value("${banking.transfer.rate-limit.window-seconds:60}") long windowSeconds) {
        if (maxTransfers < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("Transfer rate-limit settings must be positive.");
        }
        this.maxTransfers = maxTransfers;
        this.windowSeconds = windowSeconds;
        this.windowNanos = Duration.ofSeconds(windowSeconds).toNanos();
    }

    public TransferRateLimiter() {
        this(5, 60);
    }

    public synchronized void recordAttempt(Long accountId) {
        long now = System.nanoTime();
        long windowStart = now - windowNanos;
        Iterator<Map.Entry<Long, ArrayDeque<Long>>> entries = attemptsByAccount.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Long, ArrayDeque<Long>> entry = entries.next();
            ArrayDeque<Long> attempts = entry.getValue();
            discardExpired(attempts, windowStart);
            if (attempts.isEmpty()) {
                entries.remove();
            }
        }

        ArrayDeque<Long> attempts = attemptsByAccount.computeIfAbsent(accountId, ignored -> new ArrayDeque<>());
        discardExpired(attempts, windowStart);
        if (attempts.size() >= maxTransfers) {
            throw new TransferRateLimitException(
                    "Đã vượt giới hạn " + maxTransfers + " yêu cầu trong " + windowSeconds
                            + " giây. Vui lòng thử lại sau.");
        }
        attempts.addLast(now);
    }

    private void discardExpired(ArrayDeque<Long> attempts, long windowStart) {
        while (!attempts.isEmpty() && attempts.peekFirst() <= windowStart) {
            attempts.removeFirst();
        }
    }
}
