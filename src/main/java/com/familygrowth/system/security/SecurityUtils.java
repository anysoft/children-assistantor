package com.familygrowth.system.security;
import com.familygrowth.common.exception.UnauthorizedException;
import com.familygrowth.system.apikey.security.ApiKeyContext;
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
    public static ApiKeyContext apiKeyOrNull() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getDetails() instanceof ApiKeyContext key ? key : null;
    }
    public static ApiKeyContext currentApiKey() {
        ApiKeyContext key = apiKeyOrNull();
        if (key == null) throw new UnauthorizedException("此接口需要 API Key");
        return key;
    }
}
