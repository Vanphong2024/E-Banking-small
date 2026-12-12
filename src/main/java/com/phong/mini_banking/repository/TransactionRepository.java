package com.phong.mini_banking.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phong.mini_banking.entity.BankTransaction;

public interface TransactionRepository extends JpaRepository<BankTransaction,Long> {
     @Query("select t from BankTransaction t where t.transactionId = :transactionId "
             + "and (t.senderAccount.accountId = :accountId "
             + "or t.receiverAccount.accountId = :accountId)")
     Optional<BankTransaction> findByIdAndAccountId(
             @Param("transactionId") Long transactionId,
             @Param("accountId") Long accountId);
     Optional<BankTransaction> findByDepositRequestId(String depositRequestId);
     Optional<BankTransaction> findByTransferRequestId(String transferRequestId);
     List<BankTransaction> findBySenderAccount_AccountId(Long accountId);

    List<BankTransaction> findByReceiverAccount_AccountId(Long accountId);
    Page<BankTransaction> findBySenderAccount_AccountIdOrReceiverAccount_AccountIdOrderByCreatedAtDesc(
        Long senderAccountId,
        Long receiverAccountId,
        Pageable pageable);

}
