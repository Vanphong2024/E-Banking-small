package com.phong.mini_banking.service;
import com.phong.mini_banking.entity.*;
import com.phong.mini_banking.dto.CustomerCreateRequest;
import java.util.Optional;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.phong.mini_banking.repository.UserRepository;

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
    public Optional<User> getUsersById(Long id){
        return userRepository.findById(id);
    }

public User createUser(CustomerCreateRequest request) {
 if (request == null) {
     throw new IllegalArgumentException("Thông tin khách hàng không hợp lệ.");
 }
 String email = normalizeEmail(request.getEmail());
 if (userRepository.findByNormalizedEmail(email).isPresent()) {
     throw new IllegalArgumentException("Email khách hàng đã tồn tại.");
 }
 if (request.getUsername() == null || request.getUsername().isBlank()
         || request.getFullName() == null || request.getFullName().isBlank()
         || request.getPassword() == null || request.getPassword().isBlank()) {
     throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông tin khách hàng.");
 }
 String username = request.getUsername().strip();
 if (userRepository.findByUsername(username).isPresent()) {
     throw new IllegalArgumentException("Tên đăng nhập khách hàng đã tồn tại.");
 }
 User user = new User();
 user.setUsername(username);
 user.setFullName(request.getFullName().strip());
 user.setEmail(email);
 user.setRole(Role.CUSTOMER);
 String encodedPassword = passwordEncoder.encode(request.getPassword());
user.setPassword(encodedPassword);
try {
    return userRepository.saveAndFlush(user);
} catch (DataIntegrityViolationException exception) {
    throw new IllegalArgumentException(
            "Tên đăng nhập hoặc email vừa được sử dụng. Vui lòng kiểm tra lại.",
            exception);
}
}
//update user 
public User updateUser(User user){
    if (user == null || user.getUserId() == null) {
        throw new IllegalArgumentException("Không tìm thấy khách hàng cần cập nhật.");
    }
    User existing = userRepository.findById(user.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng cần cập nhật."));
    existing.setUsername(user.getUsername());
    existing.setFullName(user.getFullName());
    existing.setEmail(user.getEmail());
    return userRepository.save(existing);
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

private String normalizeEmail(String email) {
    if (email == null || email.strip().isEmpty()) {
        throw new IllegalArgumentException("Vui lòng nhập email khách hàng.");
    }
    return email.strip().toLowerCase(Locale.ROOT);
}
}
