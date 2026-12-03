package com.procureflow.identity.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.procureflow.enums.Role;
import com.procureflow.identity.entity.Department;
import com.procureflow.identity.entity.User;
import com.procureflow.identity.repository.DepartmentRepository;
import com.procureflow.identity.repository.UserRepository;

@Component
@ConditionalOnProperty(prefix = "app.bootstrap.admin", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AdminUserBootstrap implements ApplicationRunner {

  private static final Logger LOGGER = LoggerFactory.getLogger(AdminUserBootstrap.class);
  private static final String DEFAULT_DEPARTMENT_NAME = "General";
  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  private final UserRepository userRepository;
  private final DepartmentRepository departmentRepository;
  private final PasswordEncoder passwordEncoder;
  private final String adminEmail;
  private final String adminPassword;

  public AdminUserBootstrap(
      UserRepository userRepository,
      DepartmentRepository departmentRepository,
      PasswordEncoder passwordEncoder,
      @Value("${app.bootstrap.admin.email:admin@procureflow.local}") String adminEmail,
      @Value("${app.bootstrap.admin.password:}") String adminPassword) {
    this.userRepository = userRepository;
    this.departmentRepository = departmentRepository;
    this.passwordEncoder = passwordEncoder;
    this.adminEmail = adminEmail;
    this.adminPassword = adminPassword;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (userRepository.existsByRole(Role.ADMIN)) {
      return;
    }

    if (adminEmail.isBlank() || adminPassword.isBlank()) {
      throw new IllegalStateException(
          "Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to create the initial ADMIN user.");
    }

    if (userRepository.existsByEmail(adminEmail)) {
      throw new IllegalStateException("The bootstrap admin email is already assigned to a non-admin user.");
    }

    Department department = departmentRepository.findByName(DEFAULT_DEPARTMENT_NAME)
        .orElseGet(() -> {
          Department created = new Department();
          created.setName(DEFAULT_DEPARTMENT_NAME);
          created.setActive(true);
          return departmentRepository.save(created);
        });

    User admin = new User();
    admin.setEmail(adminEmail);
    admin.setPasswordHash(passwordEncoder.encode(adminPassword));
    admin.setFullName("Administrador inicial");
    admin.setRole(Role.ADMIN);
    admin.setDepartment(department);
    admin.setActive(true);
    admin.setCreatedAt(LocalDateTime.now(BUSINESS_ZONE));
    userRepository.save(admin);

    LOGGER.info("Created the initial ADMIN user from bootstrap environment settings.");
  }
}
