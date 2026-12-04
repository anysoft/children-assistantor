package com.familygrowth.system.security;

import com.familygrowth.system.user.service.UserAccountService;
import jakarta.servlet.*;import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component @RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwt; private final UserAccountService users;
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String value=request.getHeader(HttpHeaders.AUTHORIZATION);
        if(SecurityContextHolder.getContext().getAuthentication()==null&&StringUtils.hasText(value)&&value.startsWith("Bearer ")){
            try { CurrentUser user=users.principal(jwt.parseUserId(value.substring(7))); var authorities=users.authorities(user.id()).stream().map(SimpleGrantedAuthority::new).toList(); SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user,null,authorities)); }
            catch(Exception ignored){ SecurityContextHolder.clearContext(); }
        }
        chain.doFilter(request,response);
    }
}
