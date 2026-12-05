package com.familygrowth.common.config;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import com.familygrowth.system.security.JwtAuthenticationFilter;
import com.familygrowth.system.apikey.security.ApiKeyAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwt, ApiKeyAuthenticationFilter apiKey, UrlBasedCorsConfigurationSource corsSource) throws Exception {
        return http.csrf(csrf -> csrf.disable()).cors(cors -> cors.configurationSource(corsSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req,res,e) -> { res.setStatus(401); res.setContentType("application/json;charset=UTF-8"); res.getWriter().write("{\"code\":40101,\"message\":\"请先登录\",\"data\":null}"); })
                        .accessDeniedHandler((req,res,e) -> { res.setStatus(403); res.setContentType("application/json;charset=UTF-8"); res.getWriter().write("{\"code\":40301,\"message\":\"权限不足\",\"data\":null}"); }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/login","/api/v1/auth/register","/api/v1/auth/refresh",
                                "/api/v1/member-invitations/*","/api/v1/integrations/feishu/events","/api/v1/integrations/command-bots/*/events",
                                "/v3/api-docs/**","/swagger-ui.html","/swagger-ui/**","/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(apiKey, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(jwt, ApiKeyAuthenticationFilter.class).build();
    }
    @Bean FilterRegistrationBean<ApiKeyAuthenticationFilter> apiKeyFilterRegistration(ApiKeyAuthenticationFilter filter) {
        var registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
    @Bean FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        var registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean UrlBasedCorsConfigurationSource corsConfigurationSource(
            @org.springframework.beans.factory.annotation.Value("${APP_CORS_ALLOWED_ORIGINS:}") String origins) {
        CorsConfiguration c = new CorsConfiguration();
        for (String entry : origins.split(",")) {
            String origin = entry.trim();
            if (origin.isEmpty()) continue;
            java.net.URI uri = java.net.URI.create(origin);
            if (!List.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || !uri.getRawPath().isEmpty()
                    || uri.getQuery() != null || uri.getFragment() != null)
                throw new IllegalArgumentException("APP_CORS_ALLOWED_ORIGINS requires exact HTTP(S) origins");
            c.addAllowedOrigin(origin);
        }
        c.setAllowedOriginPatterns(List.of("http://localhost:*","http://127.0.0.1:*","http://[::1]:*"));c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("*"));c.setAllowCredentials(true);UrlBasedCorsConfigurationSource source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/**",c);return source; }
}
