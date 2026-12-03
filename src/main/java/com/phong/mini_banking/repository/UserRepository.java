package com.phong.mini_banking.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.phong.mini_banking.entity.User;
import com.phong.mini_banking.entity.Role;

public interface UserRepository extends JpaRepository <User,Long> {
// tìm kiếm user theo email 
    Optional<User> findByEmail(String email);
    @Query("select u from User u where lower(trim(u.email)) = :email")
    Optional<User> findByNormalizedEmail(@Param("email") String email);
    List<User> findByRole(Role role);
   // tìm kiếm user theo user
    Optional<User> findByUserId(Long userid);

}
