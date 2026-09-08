package com.familygrowth.system.admin.dto;import jakarta.validation.constraints.NotNull;import java.util.Set;public record UserRolesRequest(@NotNull Set<Long> roleIds){}
