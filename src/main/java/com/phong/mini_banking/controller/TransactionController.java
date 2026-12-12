package com.phong.mini_banking.controller;
import com.phong.mini_banking.service.BankAccountService;
import com.phong.mini_banking.service.TransactionService;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.phong.mini_banking.entity.BankAccount;
import com.phong.mini_banking.entity.User;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import com.phong.mini_banking.service.CurrentCustomerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import com.phong.mini_banking.dto.TransferRequest;
import com.phong.mini_banking.entity.BankTransaction;
import org.springframework.security.access.prepost.PreAuthorize;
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
@PreAuthorize("hasRole('CUSTOMER')")
public Map<String, String> getReceiverName(
        @RequestParam("accountNumber") String accountNumber) {
    return Map.of("receiverName", bankAccountService.getReceiverName(accountNumber));
}

@GetMapping("/{id}")
@PreAuthorize("hasRole('CUSTOMER')")
public String getTransactionById(
    @PathVariable Long id , Authentication authentication, Model model){
User user = currentCustomer.getCustomer(authentication);
BankAccount bankAccount = bankAccountService.findByUser(user);
BankTransaction transaction = transactionService.getTransactionById(id, bankAccount.getAccountId());
model.addAttribute("transaction",transaction);
return "transaction-detail";    }

//Post : thêm trasction 
@PostMapping("/transfer")
@PreAuthorize("hasRole('CUSTOMER')")
public String transfer(
        @Valid @ModelAttribute("transferRequest") TransferRequest request,
    Authentication authentication) {
    User sender = currentCustomer.getCustomer(authentication);
transactionService.transferMoney(
        sender,
        request.getReceiverAccountNumber(),
        request.getAmount(),
        request.getDescription(),
        request.getRequestId());
return "redirect:/transactions/success";
}
    @GetMapping("/success")
    public String ShowSuccessPage(){
        return "transfer-success";
    }

 
@GetMapping("/history")
@PreAuthorize("hasRole('CUSTOMER')")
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
    Page<BankTransaction> historyPage = transactionService.getTransactionHistory(
            bankAccount.getAccountId(), PageRequest.of(page, HISTORY_PAGE_SIZE));
    model.addAttribute("transactions", historyPage.getContent());
    model.addAttribute("historyPage", historyPage);
    model.addAttribute("account", bankAccount);
    model.addAttribute("currentAccountId", bankAccount.getAccountId());
    model.addAttribute("transferRequestId", UUID.randomUUID().toString());
    return "transfer";
}

}






