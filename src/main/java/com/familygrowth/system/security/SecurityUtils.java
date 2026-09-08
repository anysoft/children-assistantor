package com.familygrowth.system.security;
import com.familygrowth.common.exception.UnauthorizedException;
import org.springframework.security.core.context.SecurityContextHolder;
public final class SecurityUtils {
    private SecurityUtils() {}
    public static CurrentUser currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null ? null : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof CurrentUser user) return user;
        throw new UnauthorizedException("请先登录");
    }
    public static Long currentUserIdOrNull() {
        try { return currentUser().id(); } catch (UnauthorizedException e) { return null; }
    }
}
