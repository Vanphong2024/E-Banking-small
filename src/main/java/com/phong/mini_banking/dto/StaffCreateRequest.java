package com.phong.mini_banking.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class StaffCreateRequest {
    @NotBlank(message = "Vui lòng nhập họ tên Staff.")
    @Size(max = 100, message = "Họ tên Staff không được vượt quá 100 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email Staff.")
    @Email(message = "Email Staff không hợp lệ.")
    @Size(max = 255, message = "Email Staff không được vượt quá 255 ký tự.")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu Staff.")
    @Size(max = 72, message = "Mật khẩu Staff không được vượt quá 72 ký tự.")
    private String password;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
