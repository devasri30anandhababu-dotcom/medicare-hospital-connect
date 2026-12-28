package com.medicare.hospital.repository;

import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRole(Role role);
    List<User> findByRoleAndActiveTrue(Role role);
    long countByRole(Role role);
    long countByRoleAndActiveTrue(Role role);
}
