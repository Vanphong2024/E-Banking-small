package com.phong.mini_banking.controller;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import com.phong.mini_banking.dto.BankAccountCreateRequest;
import com.phong.mini_banking.service.BankAccountService;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataAccessException;
@Controller
@RequestMapping("/bank-account")

public class BankAccountController {
 
    private final BankAccountService bankAccountService;
    private final UserRepository userRepository;

    public BankAccountController(BankAccountService bankAccountService, UserRepository userRepository) {
        this.bankAccountService = bankAccountService;
        this.userRepository = userRepository;
    }
    @GetMapping
    public String getAllBankAccount(Model model) {
model.addAttribute(
        "accounts",
        bankAccountService.getAllBankAccount());
        return "back-account-list";
    }
//2: hiển thị fromt thêm tài khoanr 
@GetMapping("/create")
public String showCreateFrom(Model model) {
    model.addAttribute("bankAccountRequest",new BankAccountCreateRequest());
    model.addAttribute("customers", userRepository.findByRole(Role.CUSTOMER));
    return "bank-account-form";
}
// 3 sử lý thêm tài khoản 
@PostMapping("/create")
public String createBankAccount(@ModelAttribute("bankAccountRequest") BankAccountCreateRequest request,
                                RedirectAttributes flash) {
    try {
        bankAccountService.openAccountForUserId(request.getUserId());
        return "redirect:/bank-account";
    } catch (IllegalArgumentException | IllegalStateException exception) {
        flash.addFlashAttribute("error", exception.getMessage());
        return "redirect:/bank-account/create";
    } catch (DataAccessException exception) {
        flash.addFlashAttribute("error", "Không thể mở tài khoản. Vui lòng tải lại và thử lại.");
        return "redirect:/bank-account/create";
    }
}


// gửi yêu cầu tạo tài khoản 
@PostMapping("/open-account/{userId}")
public String openAccount(@PathVariable ("userId") Long userId, RedirectAttributes flash){
    try {
        bankAccountService.openAccountForUserId(userId);
        return "redirect:/staff";
    } catch (IllegalArgumentException | IllegalStateException exception) {
        flash.addFlashAttribute("error", exception.getMessage());
        return "redirect:/staff";
    } catch (DataAccessException exception) {
        flash.addFlashAttribute("error", "Không thể mở tài khoản. Vui lòng tải lại và thử lại.");
        return "redirect:/staff";
    }
}
@GetMapping("/receiver-name")
@ResponseBody
public Map<String, String> getReceiverName(
        @RequestParam("accountNumber") String accountNumber) {

    String receiverName =
            bankAccountService.getReceiverName(accountNumber);

    return Map.of("receiverName", receiverName);
}

}    