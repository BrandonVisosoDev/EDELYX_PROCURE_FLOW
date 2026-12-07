package com.procureflow.identity.api;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import com.procureflow.enums.Role;
import com.procureflow.identity.entity.User;
import com.procureflow.identity.repository.UserRepository;

@Service
public class IdentityApiImpl implements IdentityApi {

  private final UserRepository userRepository;

  public IdentityApiImpl(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public AuthenticatedUser getAuthenticatedUser(String email) {
    User user = userRepository.findByEmail(email)
        .filter(User::getActive)
        .orElseThrow(() -> new AccessDeniedException("Authenticated user is no longer active."));

    Long departmentId = user.getDepartment() == null ? null : user.getDepartment().getId();
    boolean departmentActive = user.getDepartment() != null
        && Boolean.TRUE.equals(user.getDepartment().getActive());

    return new AuthenticatedUser(user.getId(), departmentId, user.getRole(), departmentActive);
  }

  @Override
  @Transactional(readOnly = true)
  public boolean hasActiveUserWithRoleOtherThan(Role role, Long excludedUserId) {
    return userRepository.existsByRoleAndActiveTrueAndIdNot(role, excludedUserId);
  }
}
