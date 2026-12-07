package com.procureflow.identity.api;

import com.procureflow.enums.Role;

public record AuthenticatedUser(
    Long id,
    Long departmentId,
    Role role,
    boolean departmentActive) {
}
