package com.familygrowth.system.apikey;

import com.familygrowth.common.config.SecurityConfig;
import com.familygrowth.common.exception.GlobalExceptionHandler;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.common.exception.UnauthorizedException;
import com.familygrowth.system.apikey.security.ApiKeyAuthenticationFilter;
import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.apikey.service.ApiKeyAuditService;
import com.familygrowth.system.apikey.service.ApiKeyService;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.security.JwtAuthenticationFilter;
import com.familygrowth.system.security.JwtService;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.user.service.UserAccountService;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Runs the production SecurityFilterChain without a database or application schedulers. */
class ApiKeySecurityTest {
    private static final String SECRET = "ca_abcdefghijklmnop.abcdefghijklmnopqrstuvwxyz0123456789_-ABCDE";
    private static final String JWT = "test-jwt";
    private static final long USER_ID = 7L;

    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private ApiKeyService keys;
    private ApiKeyAuditService audit;
    private JwtService jwt;
    private UserAccountService users;
    private ApiKeyContext key;

    @BeforeEach
    void configureProductionSecurityChain() {
        SecurityContextHolder.clearContext();
        context = new AnnotationConfigWebApplicationContext();
        context.getEnvironment().setActiveProfiles("agent-security-probe");
        context.setServletContext(new MockServletContext());
        context.register(TestConfiguration.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        keys = context.getBean(ApiKeyService.class);
        audit = context.getBean(ApiKeyAuditService.class);
        jwt = context.getBean(JwtService.class);
        users = context.getBean(UserAccountService.class);
        key = new ApiKeyContext(9L, "Care agent", Set.of("CHILD_READ"), Set.of(100L));
        when(keys.authenticate(anyString(), anyString())).thenReturn(new ApiKeyService.AuthenticatedApiKey(
                new CurrentUser(USER_ID, "parent", Set.of()), key));
        when(jwt.parseUserId(JWT)).thenReturn(USER_ID);
        when(users.principal(USER_ID)).thenReturn(new CurrentUser(USER_ID, "parent", Set.of("SUPER_ADMIN")));
        when(users.authorities(USER_ID)).thenReturn(Set.of("SUPER_ADMIN", "RBAC_WRITE"));
    }

    @AfterEach
    void closeContext() {
        SecurityContextHolder.clearContext();
        if (context != null) context.close();
    }

    @Test
    void keyAuthenticatesAgentWithNoPlatformRolesOrAuthorities() throws Exception {
        mvc.perform(get("/api/v1/agent/me").header("X-API-Key", SECRET))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string("key=9;user=7;roles=[];authorities=[]"));

        verify(keys).authenticate(eq(SECRET), anyString());
        verify(audit).record(eq(key), eq(USER_ID), any(HttpServletRequest.class), eq(200));
        verifyNoInteractions(jwt, users);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void bearerKeySurvivesTheFollowingJwtFilter() throws Exception {
        mvc.perform(get("/api/v1/agent/me").header("Authorization", "Bearer " + SECRET))
                .andExpect(status().isOk())
                .andExpect(content().string("key=9;user=7;roles=[];authorities=[]"));

        verify(keys).authenticate(eq(SECRET), anyString());
        verifyNoInteractions(jwt, users);
    }

    @Test
    void keyCannotAccessBrowserManagementAdminOrAdjacentPaths() throws Exception {
        for (String path : new String[]{"/api/v1/me/api-keys", "/api/v1/admin/probe", "/api/v1/agentish/me"}) {
            mvc.perform(get(path).header("X-API-Key", SECRET)).andExpect(status().isForbidden());
            mvc.perform(get(path).header("Authorization", "Bearer " + SECRET)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(keys, jwt, users, audit);
    }

    @Test
    void jwtCanAccessBrowserManagementButCannotAccessAgent() throws Exception {
        mvc.perform(get("/api/v1/me/api-keys").header("Authorization", "Bearer " + JWT))
                .andExpect(status().isOk()).andExpect(content().string("browser=7;key=false"));
        mvc.perform(get("/api/v1/admin/probe").header("Authorization", "Bearer " + JWT))
                .andExpect(status().isOk());

        clearInvocations(jwt, users);
        mvc.perform(get("/api/v1/agent/me").header("Authorization", "Bearer " + JWT))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(keys, audit);
        verifyNoMoreInteractions(jwt, users);
    }

    @Test
    void missingAgentCredentialIsRejected() throws Exception {
        mvc.perform(get("/api/v1/agent/me")).andExpect(status().isUnauthorized());
        verifyNoInteractions(keys, jwt, users, audit);
    }

    @Test
    void mixedOrRepeatedCredentialHeadersNeverFallBackToAnotherIdentity() throws Exception {
        for (String path : new String[]{"/api/v1/agent/me", "/api/v1/me/api-keys"}) {
            mvc.perform(get(path).header("X-API-Key", SECRET).header("Authorization", "Bearer " + JWT))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("X-API-Key", SECRET, SECRET))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", "Bearer " + JWT, "Bearer " + SECRET))
                    .andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(keys, jwt, users, audit);
    }

    @Test
    void expiredRevokedMissingOrDisabledKeyIdentityReturnsUnauthorized() throws Exception {
        when(keys.authenticate(eq(SECRET), anyString()))
                .thenThrow(new UnauthorizedException("expired or revoked"))
                .thenThrow(new ResourceNotFoundException("用户", USER_ID));
        mvc.perform(get("/api/v1/agent/me").header("X-API-Key", SECRET))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/agent/me").header("X-API-Key", SECRET))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(jwt, users, audit);
    }

    @Test
    void missingScopeIsForbiddenAndAuditedWithTheActualStatus() throws Exception {
        mvc.perform(get("/api/v1/agent/requires-write").header("X-API-Key", SECRET))
                .andExpect(status().isForbidden());
        verify(audit).record(eq(key), eq(USER_ID), any(HttpServletRequest.class), eq(403));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void platformMethodSecurityCannotBeUsedByAnAgentKey() throws Exception {
        mvc.perform(get("/api/v1/agent/admin-probe").header("X-API-Key", SECRET))
                .andExpect(status().isForbidden());
        verify(audit).record(eq(key), eq(USER_ID), any(HttpServletRequest.class), eq(403));
    }

    @Test
    void agentBoundaryAlsoWorksWhenTheApplicationHasAContextPath() throws Exception {
        mvc.perform(get("/family/api/v1/agent/me").contextPath("/family").header("X-API-Key", SECRET))
                .andExpect(status().isOk()).andExpect(content().string("key=9;user=7;roles=[];authorities=[]"));
    }

    @org.springframework.context.annotation.Profile("agent-security-probe")
    @Configuration(proxyBeanMethods = false)
    @EnableWebSecurity
    @EnableWebMvc
    @Import(SecurityConfig.class)
    static class TestConfiguration {
        @Bean ApiKeyService apiKeyService() { return mock(ApiKeyService.class); }
        @Bean ApiKeyAuditService apiKeyAuditService() { return mock(ApiKeyAuditService.class); }
        @Bean JwtService jwtService() { return mock(JwtService.class); }
        @Bean UserAccountService userAccountService() { return mock(UserAccountService.class); }
        @Bean ApiKeyAuthenticationFilter apiKeyAuthenticationFilter(ApiKeyService keys, ApiKeyAuditService audit) {
            return new ApiKeyAuthenticationFilter(keys, audit);
        }
        @Bean JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwt, UserAccountService users) {
            return new JwtAuthenticationFilter(jwt, users);
        }
        @Bean ProbeController probeController() { return new ProbeController(); }
        @Bean GlobalExceptionHandler globalExceptionHandler() { return new GlobalExceptionHandler(); }
    }

    @org.springframework.context.annotation.Profile("agent-security-probe")
    @RestController
    static class ProbeController {
        @GetMapping("/api/v1/agent/me")
        public String agentIdentity() {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            return "key=" + SecurityUtils.currentApiKey().id() + ";user=" + SecurityUtils.currentUser().id()
                    + ";roles=" + SecurityUtils.currentUser().platformRoles()
                    + ";authorities=" + authentication.getAuthorities();
        }

        @GetMapping("/api/v1/me/api-keys")
        public String browserIdentity() {
            return "browser=" + SecurityUtils.currentUser().id() + ";key=" + (SecurityUtils.apiKeyOrNull() != null);
        }

        @GetMapping("/api/v1/agent/requires-write")
        public String requiresWrite() {
            SecurityUtils.currentApiKey().requireScope("DAILY_WRITE");
            return "written";
        }

        @PreAuthorize("hasAuthority('SUPER_ADMIN')")
        @GetMapping({"/api/v1/admin/probe", "/api/v1/agent/admin-probe"})
        public String platformOnly() { return "admin"; }
    }
}
