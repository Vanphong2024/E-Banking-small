package com.phong.mini_banking.entity;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.PrePersist;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
@Entity
@Table(name="user")
public class User {
 @Id 
 @GeneratedValue(strategy = GenerationType.IDENTITY )
    private Long userId;
   
    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;
    
    @Column(name = "password", nullable = false, length = 72)
    private String password;

     @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

        @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

     @Column(name = "created_at")
    private LocalDateTime createdAt;
    
@Enumerated(EnumType.STRING)
private Role role;

public Role getRole() {
    return role;
}
public void setRole(Role role) {
    this.role = role;
}
public void setUserId(Long userId) {
    this.userId = userId;
}
public Long getUserId(){
    return userId ; 
}
    // Getter / Setter cho username
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }


    // Getter / Setter cho password
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }


    // Getter / Setter cho fullName
    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }


    // Getter / Setter cho email
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }


    // Getter / Setter cho createdAt
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
  
@OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
private BankAccount bankAccount;

public BankAccount getBankAccount() {
    return bankAccount;
}

public void setBankAccount(BankAccount bankAccount) {
    this.bankAccount = bankAccount;
}

    // Tự động tạo thời gian khi User mới được tạo
    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}

