package com.procureflow.identity.service;

import com.procureflow.enums.Role;
import com.procureflow.identity.entity.Department;
import com.procureflow.identity.entity.User;
import com.procureflow.identity.repository.DepartmentRepository;
import com.procureflow.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserBootstrapTest {

  @Mock
  UserRepository userRepository;
  @Mock
  DepartmentRepository departmentRepository;
  @Mock
  PasswordEncoder passwordEncoder;
  @Mock
  ApplicationArguments applicationArguments;

  @Test
  void run_shouldCreateAdminWithEncodedPassword_whenNoAdminExists() {
    String email = "admin@example.test";
    String password = "temporary-bootstrap-password";
    Department department = new Department();
    department.setName("General");

    when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
    when(userRepository.existsByEmail(email)).thenReturn(false);
    when(departmentRepository.findByName("General")).thenReturn(Optional.empty());
    when(departmentRepository.save(any(Department.class))).thenReturn(department);
    when(passwordEncoder.encode(password)).thenReturn("encoded-password");

    AdminUserBootstrap bootstrap = new AdminUserBootstrap(
        userRepository, departmentRepository, passwordEncoder, email, password);
    bootstrap.run(applicationArguments);

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());
    User savedUser = userCaptor.getValue();
    assertEquals(email, savedUser.getEmail());
    assertEquals("encoded-password", savedUser.getPasswordHash());
    assertEquals(Role.ADMIN, savedUser.getRole());
    assertTrue(savedUser.getActive());
    assertEquals(department, savedUser.getDepartment());
    assertNotNull(savedUser.getCreatedAt());
    verify(passwordEncoder).encode(password);
  }

  @Test
  void run_shouldNotCreateAnotherAdmin_whenOneAlreadyExists() {
    when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

    AdminUserBootstrap bootstrap = new AdminUserBootstrap(
        userRepository, departmentRepository, passwordEncoder, "", "");
    bootstrap.run(applicationArguments);

    verify(userRepository).existsByRole(Role.ADMIN);
    verifyNoMoreInteractions(userRepository, departmentRepository, passwordEncoder);
  }

  @Test
  void run_shouldFailClearly_whenAdminPasswordIsMissing() {
    when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

    AdminUserBootstrap bootstrap = new AdminUserBootstrap(
        userRepository, departmentRepository, passwordEncoder, "admin@example.test", "");

    IllegalStateException exception = assertThrows(
        IllegalStateException.class, () -> bootstrap.run(applicationArguments));
    assertTrue(exception.getMessage().contains("BOOTSTRAP_ADMIN_PASSWORD"));
  }
}
