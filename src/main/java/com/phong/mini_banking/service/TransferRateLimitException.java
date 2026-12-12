package com.phong.mini_banking.service;

public class TransferRateLimitException extends IllegalArgumentException {
    public TransferRateLimitException(String message) {
        super(message);
    }
}
