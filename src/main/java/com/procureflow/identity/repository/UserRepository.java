package com.procureflow.identity.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.enums.Role;
import com.procureflow.identity.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

  Optional<User> findByEmail(String email);

  boolean existsByEmail(String email);

  boolean existsByRole(Role role);

  boolean existsByRoleAndActiveTrueAndIdNot(Role role, Long id);

}
