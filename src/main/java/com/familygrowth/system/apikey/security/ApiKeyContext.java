package com.familygrowth.system.apikey.security;

import com.familygrowth.common.exception.ForbiddenException;

import java.util.Set;

public record ApiKeyContext(Long id, String name, Set<String> scopes, Set<Long> childIds) {
    public ApiKeyContext {
        scopes = Set.copyOf(scopes);
        childIds = Set.copyOf(childIds);
    }

    public void requireScope(String scope) {
        if (!scopes.contains(scope)) throw new ForbiddenException("API Key 未授权该操作: " + scope);
    }

    public void requireChild(long childId) {
        if (!childIds.contains(childId)) throw new ForbiddenException("API Key 未授权该儿童");
    }
}
