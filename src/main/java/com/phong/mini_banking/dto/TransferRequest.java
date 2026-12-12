package com.phong.mini_banking.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TransferRequest {
    @NotBlank(message = "Vui lòng nhập số tài khoản người nhận.")
    @Pattern(regexp = "\\d{10}", message = "Số tài khoản người nhận phải gồm 10 chữ số.")
    private String receiverAccountNumber;

    @NotNull(message = "Vui lòng nhập số tiền chuyển.")
    @DecimalMin(value = "1", message = "Số tiền chuyển phải lớn hơn 0.")
    @Digits(integer = 13, fraction = 2, message = "Số tiền chuyển vượt quá hạn mức.")
    private BigDecimal amount;

    @Size(max = 255, message = "Nội dung chuyển khoản không được vượt quá 255 ký tự.")
    private String description;

    @NotBlank(message = "Mã yêu cầu chuyển tiền không hợp lệ. Vui lòng tải lại trang.")
    @Pattern(regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
            message = "Mã yêu cầu chuyển tiền không hợp lệ. Vui lòng tải lại trang.")
    private String requestId;

    public String getReceiverAccountNumber() {
        return receiverAccountNumber;
    }

    public void setReceiverAccountNumber(String receiverAccountNumber) {
        this.receiverAccountNumber = receiverAccountNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}
