package com.phong.mini_banking.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.service.CurrentCustomerService;
import com.phong.mini_banking.service.TransactionService;

@ControllerAdvice(assignableTypes = TransactionController.class)
public class TransactionExceptionHandler {
    private final TransactionService transactionService;
    private final CurrentCustomerService currentCustomer;

    public TransactionExceptionHandler(TransactionService transactionService,
                                       CurrentCustomerService currentCustomer) {
        this.transactionService = transactionService;
        this.currentCustomer = currentCustomer;
    }

    @ExceptionHandler({IllegalArgumentException.class, BindException.class})
    public Object handleTransferInputError(Exception exception, RedirectAttributes flash,
                                           HttpServletRequest request) {
        String message = exception instanceof BindException bindingException
                ? bindingException.getBindingResult().getFieldError() == null
                        ? "Thông tin chuyển tiền không hợp lệ."
                        : bindingException.getBindingResult().getFieldError().getDefaultMessage()
                : exception.getMessage();
        if (isReceiverLookupRequest(request)) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    message == null ? "Số tài khoản người nhận không hợp lệ." : message));
        }
        flash.addFlashAttribute("error", message);
        return "redirect:/transactions/transfer";
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleTransferDuplicate(
            @RequestParam(name = "receiverAccountNumber", required = false) String receiverAccountNumber,
            @RequestParam(name = "amount", required = false) BigDecimal amount,
            @RequestParam(name = "description", required = false) String description,
            @RequestParam(name = "requestId", required = false) String requestId,
            Authentication authentication,
            RedirectAttributes flash) {
        User sender = currentCustomer.getCustomer(authentication);
        try {
            if (transactionService.resolveDuplicateTransfer(
                    sender, receiverAccountNumber, amount, description, requestId)) {
                return "redirect:/transactions/success";
            }
        } catch (IllegalArgumentException conflict) {
            flash.addFlashAttribute("error", conflict.getMessage());
            return "redirect:/transactions/transfer";
        }
        return transferWriteError(flash);
    }

    @ExceptionHandler(DataAccessException.class)
    public Object handleTransferDataError(DataAccessException exception, RedirectAttributes flash,
                                          HttpServletRequest request) {
        if (isReceiverLookupRequest(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Không thể tra cứu người nhận."));
        }
        return transferWriteError(flash);
    }

    private boolean isReceiverLookupRequest(HttpServletRequest request) {
        return "GET".equals(request.getMethod())
                && "/transactions/receiver-name".equals(request.getServletPath());
    }

    private String transferWriteError(RedirectAttributes flash) {
        flash.addFlashAttribute("error",
                "Không thể ghi nhận giao dịch. Vui lòng kiểm tra lịch sử trước khi thử lại.");
        return "redirect:/transactions/transfer";
    }
}
