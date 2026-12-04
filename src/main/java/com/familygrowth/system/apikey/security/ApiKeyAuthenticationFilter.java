package com.familygrowth.system.apikey.security;

import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.common.exception.UnauthorizedException;
import com.familygrowth.system.apikey.service.ApiKeyAuditService;
import com.familygrowth.system.apikey.service.ApiKeyService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-API-Key";
    private final ApiKeyService keys;
    private final ApiKeyAuditService audit;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean agentPath = path.equals("/api/v1/agent") || path.startsWith("/api/v1/agent/");
        List<String> keyHeaders = Collections.list(request.getHeaders(HEADER));
        List<String> authorization = Collections.list(request.getHeaders(HttpHeaders.AUTHORIZATION));
        if (keyHeaders.size() > 1 || authorization.size() > 1 || !keyHeaders.isEmpty() && !authorization.isEmpty()) {
            reject(response, 401, "请仅提供一种且唯一的鉴权凭据");
            return;
        }
        String value = authorization.isEmpty() ? null : authorization.getFirst();
        String bearer = value != null && value.regionMatches(true, 0, "Bearer ca_", 0, 10) ? value.substring(7) : null;
        String secret = keyHeaders.isEmpty() ? bearer : keyHeaders.getFirst();
        if (secret == null) {
            if (agentPath) reject(response, 401, "此接口需要 API Key");
            else chain.doFilter(request, response);
            return;
        }
        if (!agentPath) {
            reject(response, 403, "API Key 仅可访问 Agent 接口");
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        ApiKeyService.AuthenticatedApiKey authenticated;
        try { authenticated = keys.authenticate(secret, request.getRemoteAddr()); }
        catch (UnauthorizedException | ResourceNotFoundException e) {
            SecurityContextHolder.clearContext();
            reject(response, 401, "API Key 无效、已过期或已撤销");
            return;
        }
        var token = new UsernamePasswordAuthenticationToken(authenticated.user(), null, List.of());
        token.setDetails(authenticated.context());
        SecurityContextHolder.getContext().setAuthentication(token);
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            audit.record(authenticated.context(), authenticated.user().id(), request, completed ? response.getStatus() : 500);
            SecurityContextHolder.clearContext();
        }
    }

    private void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + (status == 401 ? 40101 : 40301)
                + ",\"message\":\"" + message + "\",\"data\":null}");
    }
}
