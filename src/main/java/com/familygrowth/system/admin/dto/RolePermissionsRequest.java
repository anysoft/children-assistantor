package com.familygrowth.system.admin.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record RolePermissionsRequest(@NotNull Set<Long> permissionIds) {}
