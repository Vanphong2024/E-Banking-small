package com.phong.mini_banking.service;
import com.phong.mini_banking.entity.*;
import com.phong.mini_banking.dto.CustomerCreateRequest;
import com.phong.mini_banking.dto.CustomerUpdateRequest;
import com.phong.mini_banking.dto.CustomerResponse;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.phong.mini_banking.repository.UserRepository;
import com.phong.mini_banking.util.EmailNormalizer;

@Service 
public class UserService {  
private final UserRepository userRepository; 
private final PasswordEncoder passwordEncoder;
public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder)
{
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
}
 // list  user
 public Page<User> getAllUsers(String search, String status, Pageable pageable){
    return userRepository.findCustomers(Role.CUSTOMER, search == null ? "" : search.strip(),
            status == null ? "all" : status, pageable);
 }
    // find user theo id 
    public Optional<CustomerResponse> getUsersById(Long id){
            return userRepository.findById(id).map(CustomerResponse::new);
    }

    public CustomerResponse createUser(CustomerCreateRequest request) {
 if (request == null) {
     throw new IllegalArgumentException("Thông tin khách hàng không hợp lệ.");
 }
 if (request.getUsername() == null || request.getUsername().isBlank()
         || request.getFullName() == null || request.getFullName().isBlank()
         || request.getPassword() == null || request.getPassword().isBlank()) {
     throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin khách hàng.");
 }
 String email = EmailNormalizer.normalize(request.getEmail());
 String username = request.getUsername().strip();
 String fullName = request.getFullName().strip();
 String password = request.getPassword();
 if (username.length() > 100 || fullName.length() > 100 || email.length() > 255 || password.length() > 72) {
     throw new IllegalArgumentException("Thông tin khách hàng vượt quá độ dài cho phép.");
 }
 if (userRepository.findByNormalizedEmail(email).isPresent()) {
     throw new IllegalArgumentException("Email khách hàng đã tồn tại.");
 }
 if (userRepository.findByUsername(username).isPresent()) {
     throw new IllegalArgumentException("Tên đăng nhập khách hàng đã tồn tại.");
 }
 User user = new User();
 user.setUsername(username);
 user.setFullName(fullName);
 user.setEmail(email);
 user.setRole(Role.CUSTOMER);
 String encodedPassword = passwordEncoder.encode(password);
user.setPassword(encodedPassword);
try {
    return new CustomerResponse(userRepository.saveAndFlush(user));
} catch (DataIntegrityViolationException exception) {
    throw new IllegalArgumentException(
            "Tên đăng nhập hoặc email vừa được sử dụng. Vui lòng kiểm tra lại.",
            exception);
}
}
//update user 
public CustomerResponse updateUser(Long userId, CustomerUpdateRequest request){
    if (userId == null || request == null) {
        throw new IllegalArgumentException("Không tìm thấy khách hàng cần cập nhật.");
    }
    String username = request.getUsername() == null ? "" : request.getUsername().strip();
    String fullName = request.getFullName() == null ? "" : request.getFullName().strip();
    String email = EmailNormalizer.normalize(request.getEmail());
    if (username.isBlank() || fullName.isBlank()) {
        throw new IllegalArgumentException("Tên đăng nhập và họ tên không được để trống.");
    }
    if (username.length() > 100 || fullName.length() > 100 || email.length() > 255) {
        throw new IllegalArgumentException("Thông tin khách hàng vượt quá độ dài cho phép.");
    }

    User existing = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng cần cập nhật."));
    userRepository.findByUsername(username)
            .filter(other -> !other.getUserId().equals(userId))
            .ifPresent(other -> { throw new IllegalArgumentException("Tên đăng nhập khách hàng đã tồn tại."); });
    userRepository.findByNormalizedEmail(email)
            .filter(other -> !other.getUserId().equals(userId))
            .ifPresent(other -> { throw new IllegalArgumentException("Email khách hàng đã tồn tại."); });
    existing.setUsername(username);
    existing.setFullName(fullName);
    existing.setEmail(email);
    return new CustomerResponse(userRepository.save(existing));
}

public User changePassword(Long userId, String newPassword) {
    if (newPassword == null || newPassword.isBlank()) {
        throw new IllegalArgumentException("Mật khẩu mới không được để trống.");
    }
    User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng."));
    user.setPassword(passwordEncoder.encode(newPassword));
    return userRepository.save(user);
}
//delet user 
public void deleteUser(Long id ){
    userRepository.deleteById(id);
}

}
