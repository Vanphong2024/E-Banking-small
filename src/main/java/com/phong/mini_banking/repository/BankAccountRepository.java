package com.phong.mini_banking.repository;
import com.phong.mini_banking.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.phong.mini_banking.entity.BankAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface BankAccountRepository extends JpaRepository<BankAccount,Long> {

   @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
   @org.springframework.data.jpa.repository.Query("select a from BankAccount a where a.accountId = :id")
   Optional<BankAccount> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);

   @Query("select a.accountId from BankAccount a where a.user = :user")
   Optional<Long> findAccountIdByUser(@Param("user") User user);

   @Query("select a.accountId from BankAccount a where a.accountNumber = :accountNumber")
   Optional<Long> findAccountIdByAccountNumber(@Param("accountNumber") String accountNumber);

    // hàm sinh xố ngần nhiên cho tài khoản
    boolean existsByAccountNumber(String accountNumber) ;
   // kiểm tra xem user đã có tài khoản chưa 
    boolean existsByUser_UserId(Long userId) ;
   // tìm tài khoản ngân hàng theo id của user
   Optional<BankAccount> findByUser(User user);
   // tìm tài khoản ngân hàng theo số tk 
   Optional<BankAccount> findByAccountNumber(String accountNumber);
}
