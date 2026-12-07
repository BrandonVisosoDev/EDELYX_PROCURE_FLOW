package com.procureflow.identity.api;

import com.procureflow.enums.Role;

public interface IdentityApi {

  AuthenticatedUser getAuthenticatedUser(String email);

  boolean hasActiveUserWithRoleOtherThan(Role role, Long excludedUserId);
}
