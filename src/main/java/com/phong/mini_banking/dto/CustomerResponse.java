package com.phong.mini_banking.dto;

import com.phong.mini_banking.entity.User;

public class CustomerResponse {
    private final Long userId;
    private final String username;
    private final String fullName;
    private final String email;

    public CustomerResponse(User user) {
        this.userId = user.getUserId();
        this.username = user.getUsername();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }
}
