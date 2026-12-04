package com.familygrowth.system.apikey.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record CreateApiKeyRequest(
        @NotBlank @Size(max = 64) String name,
        @NotEmpty @Size(max = 1024) Set<@NotBlank String> scopes,
        @NotNull @Size(max = 100) Set<@NotNull @Positive Long> childIds,
        @Min(1) @Max(365) Integer expiresInDays, boolean accountWide) {
    public CreateApiKeyRequest(String name, Set<String> scopes, Set<Long> childIds, Integer expiresInDays) {
        this(name, scopes, childIds, expiresInDays, false);
    }
}
