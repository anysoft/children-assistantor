package com.familygrowth.system.apikey.security;

import com.familygrowth.common.exception.ForbiddenException;

import java.util.Set;

public record ApiKeyContext(Long id, String name, Set<String> scopes, Set<Long> childIds, boolean accountWide) {
    public ApiKeyContext(Long id, String name, Set<String> scopes, Set<Long> childIds) {
        this(id, name, scopes, childIds, false);
    }
    public boolean includesChild(long childId) { return accountWide || childIds.contains(childId); }

    public ApiKeyContext {
        scopes = Set.copyOf(scopes);
        childIds = Set.copyOf(childIds);
    }

    public void requireScope(String scope) {
        if (!scopes.contains(scope)) throw new ForbiddenException("API Key 未授权该操作: " + scope);
    }

    public void requireChild(long childId) {
        if (!includesChild(childId)) throw new ForbiddenException("API Key 未授权该儿童");
    }
}
