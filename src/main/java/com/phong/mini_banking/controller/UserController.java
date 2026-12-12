package com.phong.mini_banking.controller;
import com.phong.mini_banking.dto.CustomerCreateRequest;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;


@Controller
@RequestMapping("/staff")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // List User
    @GetMapping
    public String getAllUsers(Model model, @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "") String search,
                              @RequestParam(defaultValue = "all") String status) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số trang không hợp lệ.");
        }
        if (!java.util.Set.of("all", "ACTIVE", "LOCKED", "PENDING").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bộ lọc trạng thái không hợp lệ.");
        }
        Page<User> usersPage = userService.getAllUsers(search, status,
                PageRequest.of(page, 10, org.springframework.data.domain.Sort.by("userId").ascending()));
        var users = usersPage.getContent();
        model.addAttribute("users", users);
        model.addAttribute("usersPage", usersPage);
        model.addAttribute("usersPageCount", Math.max(1, usersPage.getTotalPages()));
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        java.util.Map<Long, String> depositRequestIds = new java.util.HashMap<>();
        for (User user : users) {
            if (user.getBankAccount() != null) {
                depositRequestIds.put(user.getBankAccount().getAccountId(), java.util.UUID.randomUUID().toString());
            }
        }
        model.addAttribute("depositRequestIds", depositRequestIds);
        return "staff";
    }

@GetMapping("/create")
public String showCreateFrom(Model model) {
model.addAttribute("customer",new CustomerCreateRequest());
return "staff-form";

}
    // Add User
    @PostMapping ("/create")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('STAFF_CUSTOMER_ACCOUNT')")
    public String createUser(@Valid @ModelAttribute("customer") CustomerCreateRequest customer,
                             org.springframework.validation.BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            customer.setPassword("");
            model.addAttribute("error", bindingResult.getFieldError().getDefaultMessage());
            return "staff-form";
        }
        try {
        userService.createUser(customer);
        return "redirect:/staff";
        } catch (IllegalArgumentException exception) {
            customer.setPassword("");
            model.addAttribute("error", exception.getMessage());
            return "staff-form";
        }
    }

    // // Update User
    // @PostMapping("/save")
    // public String updateUser(     
    //         @ModelAttribute User user) {
    //     userService.updateUser(user);

    //     return "redirect:/user";
    // }
    

    // // Delete User
    // @PostMapping("/{id}/delete")
    // public String deleteUser(@PathVariable Long id) {

    //     userService.deleteUser(id);

    //     return "redirect:/users";
    // }

    
}
