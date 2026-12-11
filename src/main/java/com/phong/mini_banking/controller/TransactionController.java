package com.phong.mini_banking.controller;
import com.phong.mini_banking.entity.transaction;
import com.phong.mini_banking.service.BankAccountService;
import com.phong.mini_banking.service.TransactionService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.phong.mini_banking.entity.BankAccount;
import com.phong.mini_banking.entity.User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import com.phong.mini_banking.service.CurrentCustomerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Controller
@RequestMapping("/transactions")
public class TransactionController {
    private static final int HISTORY_PAGE_SIZE = 20;

    private final BankAccountService bankAccountService;
private final TransactionService transactionService;
private final CurrentCustomerService currentCustomer;

public TransactionController (TransactionService   transactionService ,
     BankAccountService bankAccountService,
     CurrentCustomerService currentCustomer
    
)
{
    this.transactionService =  transactionService;
    this.bankAccountService = bankAccountService;
    this.currentCustomer = currentCustomer;
    }
    @GetMapping("/transfer")
    public String showTransferForm(Authentication authentication, Model model,
                                   @RequestParam(defaultValue = "0") int page) {
        return showHistoryPage(authentication, model, page);
}

@GetMapping("/receiver-name")
@ResponseBody
public Map<String, String> getReceiverName(
        @RequestParam("accountNumber") String accountNumber) {
    return Map.of("receiverName", bankAccountService.getReceiverName(accountNumber));
}

@GetMapping("/{id}")
public String getTransactionById(
    @PathVariable Long id , Authentication authentication, Model model){
User user = currentCustomer.getCustomer(authentication);
BankAccount bankAccount = bankAccountService.findByUser(user);
transaction transaction = transactionService.getTransactionById(id, bankAccount.getAccountId());
model.addAttribute("transaction",transaction);
return "transaction-detail";    }

//Post : thêm trasction 
@PostMapping("/transfer")
public String transfer(
     @RequestParam("receiverAccountNumber") String receiverAccountNumber,
        @RequestParam("amount") BigDecimal amount,
        @RequestParam(name = "description", defaultValue = "") String description,
        @RequestParam("requestId") String requestId,
        Authentication authentication,
        RedirectAttributes flash) {

    User sender = currentCustomer.getCustomer(authentication);

    try {
        transactionService.transferMoney(
            sender,
            receiverAccountNumber,
            amount,
            description,
            requestId
        );

        return "redirect:/transactions/success";

    } catch (IllegalArgumentException e) {
        flash.addFlashAttribute("error", e.getMessage());
        return "redirect:/transactions/transfer";
    } catch (DataIntegrityViolationException e) {
        try {
            if (transactionService.resolveDuplicateTransfer(
                    sender, receiverAccountNumber, amount, description, requestId)) {
                return "redirect:/transactions/success";
            }
        } catch (IllegalArgumentException conflict) {
            flash.addFlashAttribute("error", conflict.getMessage());
            return "redirect:/transactions/transfer";
        }
        flash.addFlashAttribute("error", "Không thể ghi nhận giao dịch. Vui lòng kiểm tra lịch sử trước khi thử lại.");
        return "redirect:/transactions/transfer";
    } catch (org.springframework.dao.DataAccessException e) {
        flash.addFlashAttribute("error", "Tài khoản vừa được cập nhật. Vui lòng kiểm tra lịch sử và thử lại.");
        return "redirect:/transactions/transfer";
    }
}
    @GetMapping("/success")
    public String ShowSuccessPage(){
        return "transfer-success";
    }

 
@GetMapping("/history")
public String showHistory(Authentication authentication, Model model,
                          @RequestParam(defaultValue = "0") int page) {
    return showHistoryPage(authentication, model, page);
}

private String showHistoryPage(Authentication authentication, Model model, int page) {
    if (page < 0) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số trang không hợp lệ.");
    }
    User user = currentCustomer.getCustomer(authentication);
    BankAccount bankAccount = bankAccountService.findByUser(user);
    Page<transaction> historyPage = transactionService.getTransactionHistory(
            bankAccount.getAccountId(), PageRequest.of(page, HISTORY_PAGE_SIZE));
    model.addAttribute("transactions", historyPage.getContent());
    model.addAttribute("historyPage", historyPage);
    model.addAttribute("account", bankAccount);
    model.addAttribute("currentAccountId", bankAccount.getAccountId());
    model.addAttribute("transferRequestId", UUID.randomUUID().toString());
    return "transfer";
}

}






