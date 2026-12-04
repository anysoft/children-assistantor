package com.familygrowth.system.apikey.catalog;

import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.user.service.UserAccountService;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class AgentBusinessRoutes implements WebMvcConfigurer {
    private final UserAccountService users;
    private final ChildPermissionService members;

    public AgentBusinessRoutes(UserAccountService users, ChildPermissionService members) {
        this.users = users;
        this.members = members;
    }

    /** Register another mapping to the same controller method, retaining binding, validation and method security. */
    @Bean
    SmartInitializingSingleton registerAgentRoutes(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping) {
        return () -> mapping.getHandlerMethods().forEach((info, handler) -> {
            for (String path : info.getPatternValues()) {
                if (!path.startsWith("/api/v1/")) continue;
                for (var method : info.getMethodsCondition().getMethods()) {
                    var op = AgentOperations.get(method.name() + ":" + path.substring(7));
                    if (op == null) continue;
                    var alias = info.mutate().paths(AgentOperations.PREFIX + op.path()).methods(method).build();
                    mapping.registerMapping(alias, handler.getBean(), handler.getMethod());
                }
            }
        });
    }

    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                String pattern = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
                if (pattern.startsWith(AgentOperations.PREFIX + "/")) {
                    authorize(request, pattern);
                } else if (SecurityUtils.apiKeyOrNull() != null && !pattern.startsWith("/api/v1/agent/")) {
                    throw new ForbiddenException("该接口未开放给 Agent");
                }
                return true;
            }
        });
    }

    private void authorize(HttpServletRequest request, String pattern) {
        var key = SecurityUtils.currentApiKey();
        var operation = AgentOperations.get(request.getMethod() + ":" + pattern.substring(AgentOperations.PREFIX.length()));
        if (operation == null) throw new ForbiddenException("该操作不可授权");
        key.requireScope(operation.code());
        long user = SecurityUtils.currentUser().id();
        if (!key.accountWide()) {
            if (operation.accountOnly()) throw new ForbiddenException("该操作需要账号范围授权");
            var variables = (Map<?, ?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            long child;
            try { child = Long.parseLong(String.valueOf(variables.get(operation.childVariable()))); }
            catch (NumberFormatException e) { throw new ForbiddenException("无效儿童标识"); }
            key.requireChild(child);
            if (members.find(user, child) == null) throw new ForbiddenException("儿童成员权限已变更");
        }
        if (!operation.authorities().isEmpty()) {
            var authorities = users.authorities(user);
            if (!operation.available(authorities)) throw new ForbiddenException("当前账号缺少后台权限");
            var principal = users.principal(user);
            var authentication = new UsernamePasswordAuthenticationToken(principal, null,
                    authorities.stream().map(SimpleGrantedAuthority::new).toList());
            authentication.setDetails(key);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
    }
}
