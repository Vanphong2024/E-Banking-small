package com.phong.mini_banking.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.phong.mini_banking.entity.BankAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.OneToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
@Entity
@Table(name = "bank_accounts")
public class BankAccount {
    @Id 
  @GeneratedValue(strategy = GenerationType.IDENTITY)
      @Column(name = "account_id")
      private Long accountId;

@OneToOne(fetch = FetchType.LAZY)
   @JoinColumn(name = "user_id", nullable = false, unique = true,
           foreignKey = @ForeignKey(name = "fk_bank_accounts_user"))
    private User user; 
    @Column(name="account_number", nullable=false , unique=true , length = 20 )
private String accountNumber; 
 
@Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;


    @Column(name = "account_type", length = 30)
    private String accountType = "SAVINGS";


    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at")
    private LocalDateTime createdAt;
    public Long getAccountId() {
        return accountId;
    }
    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }
    public void  setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
       
    }   
    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
    return balance;
}

public void setBalance(BigDecimal balance) {
    this.balance = balance;
}

    public void setUser(User user) {
        this.user = user;
   
    }
    public User getUser() {
        return user;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
