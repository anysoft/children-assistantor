package com.familygrowth.system.apikey.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record ApiKeyPermissions(@NotEmpty @Size(max = 1024) Set<@NotBlank String> scopes,
                               @NotNull @Size(max = 100) Set<@NotNull @Positive Long> childIds,
                               boolean accountWide) {}
