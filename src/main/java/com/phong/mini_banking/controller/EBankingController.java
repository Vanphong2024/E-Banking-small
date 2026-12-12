package com.phong.mini_banking.controller;
import com.phong.mini_banking.entity.BankAccount;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.service.BankAccountService;
import com.phong.mini_banking.service.CurrentCustomerService;
import org.springframework.security.core.Authentication;
@Controller 
public class EBankingController {
 private final BankAccountService bankAccountService;
 private final CurrentCustomerService currentCustomer;
 public EBankingController(
       BankAccountService bankAccountService,
       CurrentCustomerService currentCustomer){
    this.bankAccountService = bankAccountService;
    this.currentCustomer = currentCustomer;
  }
  @GetMapping("/ebanking")
  public String showEbankingPage(Model model, Authentication authentication) {
    User user = currentCustomer.getCustomer(authentication);
  
  BankAccount bankAccount = bankAccountService.findByUser(user);
  //lưu lại sang ebanking.html
  model.addAttribute("user", user);
  model.addAttribute("account",bankAccount);
  return "ebanking";
  }

}