package com.phong.mini_banking.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.phong.mini_banking.entity.Admin;
import com.phong.mini_banking.entity.Role;
import java.util.List;

@Repository
public interface Adminrepository extends JpaRepository<Admin, Long> {
 
       Optional<Admin> findByEmail(String email);

       @Query("select a from Admin a where lower(trim(a.email)) = :email")
       Optional<Admin> findByNormalizedEmail(@Param("email") String email);

       List<Admin> findByRole(Role role);

       long countByRole(Role role);

}
