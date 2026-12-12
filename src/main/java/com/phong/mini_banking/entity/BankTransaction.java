package com.phong.mini_banking.entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;

    
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_sender_created", columnList = "sender_account_id, created_at"),
        @Index(name = "idx_transactions_receiver_created", columnList = "receiver_account_id, created_at")
})
public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) 
     @Column(name = "transaction_id")
    private Long transactionId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "deposit_request_id", unique = true, length = 36)
    private String depositRequestId;

    @Column(name = "transfer_request_id", unique = true, length = 36)
    private String transferRequestId;

    @Column(name = "performed_by", length = 255)
    private String performedBy;

    public String getDepositRequestId() { return depositRequestId; }
    public void setDepositRequestId(String depositRequestId) { this.depositRequestId = depositRequestId; }
    public String getTransferRequestId() { return transferRequestId; }
    public void setTransferRequestId(String transferRequestId) { this.transferRequestId = transferRequestId; }
    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    // senders and recives 
    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "sender_account_id", nullable = true,
            foreignKey = @ForeignKey(name = "fk_transactions_sender_account"))
    private BankAccount senderAccount;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "receiver_account_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_transactions_receiver_account"))
    private BankAccount receiverAccount;


      public Long getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public BankAccount getSenderAccount() {
        return senderAccount;
    }

    public void setSenderAccount(BankAccount senderAccount) {
        this.senderAccount = senderAccount;
    }

    public BankAccount getReceiverAccount() {
        return receiverAccount;
    }

    public void setReceiverAccount(BankAccount receiverAccount) {
        this.receiverAccount = receiverAccount;
    }
  
 
  }   
