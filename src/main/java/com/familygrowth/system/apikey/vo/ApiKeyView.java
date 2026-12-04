package com.familygrowth.system.apikey.vo;

import com.familygrowth.system.apikey.entity.ApiKey;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public record ApiKeyView(Long id, String name, String prefix, Set<String> scopes, Set<Long> childIds,
                         Instant expiresAt, Instant createdAt, Instant lastUsedAt, String lastUsedIp,
                         Instant revokedAt, String status) {
    public static ApiKeyView of(ApiKey key, Instant now) {
        return new ApiKeyView(key.getId(), key.getName(), key.getPrefix(),
                Set.copyOf(Arrays.asList(key.getScopes().split(","))),
                Arrays.stream(key.getChildIds().split(",")).map(Long::valueOf).collect(Collectors.toSet()),
                key.getExpiresAt().toInstant(ZoneOffset.UTC), key.getCreatedAt().toInstant(ZoneOffset.UTC),
                key.getLastUsedAt() == null ? null : key.getLastUsedAt().toInstant(ZoneOffset.UTC),
                key.getLastUsedIp(), key.getRevokedAt() == null ? null : key.getRevokedAt().toInstant(ZoneOffset.UTC),
                key.getRevokedAt() != null ? "REVOKED" :
                        key.getExpiresAt().toInstant(ZoneOffset.UTC).isAfter(now) ? "ACTIVE" : "EXPIRED");
    }
}
