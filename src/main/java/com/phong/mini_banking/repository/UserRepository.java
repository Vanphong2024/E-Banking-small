package com.phong.mini_banking.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.entity.Role;

public interface UserRepository extends JpaRepository <User,Long> {
// tìm kiếm user theo email 
    Optional<User> findByEmail(String email);
    Optional<User> findByUsername(String username);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.userId = :id")
    Optional<User> findLockedById(@Param("id") Long id);
    @Query("select u from User u where lower(trim(u.email)) = :email")
    Optional<User> findByNormalizedEmail(@Param("email") String email);
    @Query(value = "select u from User u left join u.bankAccount ba "
            + "where (u.role = :role or u.role is null) "
            + "and (:search = '' or lower(u.username) like lower(concat('%', :search, '%')) "
            + "or lower(u.fullName) like lower(concat('%', :search, '%')) "
            + "or lower(u.email) like lower(concat('%', :search, '%')) "
            + "or lower(ba.accountNumber) like lower(concat('%', :search, '%')) "
            + "or cast(u.userId as string) like concat('%', :search, '%')) "
            + "and (:status = 'all' "
            + "or (:status = 'PENDING' and ba.accountId is null) "
            + "or (:status = 'ACTIVE' and ba.status = 'ACTIVE') "
            + "or (:status = 'LOCKED' and ba.accountId is not null and ba.status <> 'ACTIVE'))",
            countQuery = "select count(u) from User u left join u.bankAccount ba "
                    + "where (u.role = :role or u.role is null) "
                    + "and (:search = '' or lower(u.username) like lower(concat('%', :search, '%')) "
                    + "or lower(u.fullName) like lower(concat('%', :search, '%')) "
                    + "or lower(u.email) like lower(concat('%', :search, '%')) "
                    + "or lower(ba.accountNumber) like lower(concat('%', :search, '%')) "
                    + "or cast(u.userId as string) like concat('%', :search, '%')) "
                    + "and (:status = 'all' "
                    + "or (:status = 'PENDING' and ba.accountId is null) "
                    + "or (:status = 'ACTIVE' and ba.status = 'ACTIVE') "
                    + "or (:status = 'LOCKED' and ba.accountId is not null and ba.status <> 'ACTIVE'))")
    Page<User> findCustomers(@Param("role") Role role, @Param("search") String search,
                             @Param("status") String status, Pageable pageable);
    List<User> findByRole(Role role);
   // tìm kiếm user theo user
    Optional<User> findByUserId(Long userid);

}
