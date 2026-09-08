package com.familygrowth.system.security;
import java.security.Principal;
import java.util.Set;
public record CurrentUser(Long id, String username, Set<String> platformRoles) implements Principal {
    @Override public String getName() { return username; }
}
