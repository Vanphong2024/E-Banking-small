package com.phong.mini_banking.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.phong.mini_banking.entity.transaction;

public interface TransactionRepository extends JpaRepository<transaction,Long> {
     @Query("select t from transaction t where t.transactionId = :transactionId "
             + "and (t.senderAccount.accountId = :accountId "
             + "or t.receiverAccount.accountId = :accountId)")
     Optional<transaction> findByIdAndAccountId(
             @Param("transactionId") Long transactionId,
             @Param("accountId") Long accountId);
     Optional<transaction> findByDepositRequestId(String depositRequestId);
     Optional<transaction> findByTransferRequestId(String transferRequestId);
     List<transaction> findBySenderAccount_AccountId(Long accountId);

    List<transaction> findByReceiverAccount_AccountId(Long accountId);
    Page<transaction> findBySenderAccount_AccountIdOrReceiverAccount_AccountIdOrderByCreatedAtDesc(
        Long senderAccountId,
        Long receiverAccountId,
        Pageable pageable);

}
