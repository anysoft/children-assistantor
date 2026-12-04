package com.familygrowth.system.apikey;

import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.health.service.TemperatureService;
import com.familygrowth.system.apikey.catalog.AgentOperations;
import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.apikey.service.*;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.user.service.UserAccountService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:agent_routes;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "children-assistantor.auth.jwt-secret=isolated-agent-api-test-secret-at-least-32-bytes",
        "children-assistantor.alert.scheduler-cron=-", "children-assistantor.daily.task-cron=-",
        "children-assistantor.daily.reminder-cron=-", "reports.enabled=false", "notification.enabled=false"
})
class AgentBusinessApiTest {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter chain;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping;
    @MockitoBean ApiKeyService keys;
    @MockitoBean ApiKeyAuditService audit;
    @MockitoBean ChildPermissionService members;
    @MockitoBean UserAccountService users;
    @MockitoBean TemperatureService temperatures;
    MockMvc mvc;
    static final String BASE = AgentOperations.PREFIX;
    static final String TEMP = "GET:/children/{childId}/temperatures";

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(chain).build();
    }

    void grant(boolean wide, Set<String> scopes) {
        var key = new ApiKeyContext(4L, "agent", scopes, wide ? Set.of() : Set.of(10L), wide);
        when(keys.authenticate(eq("test-key"), any())).thenReturn(new ApiKeyService.AuthenticatedApiKey(
                new CurrentUser(7L, "issuer", Set.of()), key));
    }

    @Test void catalogExactlyMatchesRegisteredBusinessAliasesAndReservesSecurityOperations() {
        var registered = new HashSet<String>();
        var originals = new HashSet<String>();
        mapping.getHandlerMethods().forEach((info, method) -> {
            for (String p : info.getPatternValues()) for (var verb : info.getMethodsCondition().getMethods()) {
                if (p.startsWith(BASE + "/")) registered.add(verb + ":" + p.substring(BASE.length()));
                else if (p.startsWith("/api/v1/") && !p.startsWith("/api/v1/agent/"))
                    originals.add(verb + ":" + p.substring(7));
            }
        });
        assertThat(registered).hasSameElementsAs(AgentOperations.all().stream().map(AgentOperations.Operation::code).toList());
        originals.removeAll(registered);
        assertThat(originals).allMatch(code -> code.contains(":/auth/") || code.contains(":/me/api-keys")
                || code.contains(":/integrations/") || code.contains("invitations") || code.contains("owner-transfer")
                || code.contains("/members/") || code.contains("command-bot") || code.contains("alert-route")
                || code.contains("/push/subscriptions") || code.startsWith("PUT:/admin/users/")
                || code.startsWith("PUT:/admin/roles/"));
        assertThat(registered).noneMatch(code -> code.contains("password") || code.contains("api-keys")
                || code.contains("invitations") || code.contains("owner-transfer")
                || code.startsWith("PUT:/admin/users/") || code.startsWith("PUT:/admin/roles/"));
    }

    @Test void publishedSpecificationDocumentsTheAliasAndItsAuthentication() throws Exception {
        var response = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse();
        var spec = tools.jackson.databind.json.JsonMapper.builder().build().readTree(response.getContentAsByteArray());
        var operation = spec.path("paths").path(BASE + "/children/{childId}/temperatures").path("post");
        assertThat(operation.has("requestBody")).isTrue();
        assertThat(operation.path("security").get(0).has("AgentApiKey")).isTrue();
    }

    @Test void scopeAndChildBoundariesRunBeforeTheRealController() throws Exception {
        grant(false, Set.of(TEMP));
        when(members.find(7L,10L)).thenReturn(new ChildMember());
        mvc.perform(get(BASE + "/children/10/temperatures").header("X-API-Key","test-key")).andExpect(status().isOk());
        mvc.perform(get(BASE + "/children/11/temperatures").header("X-API-Key","test-key")).andExpect(status().isForbidden());
        mvc.perform(post(BASE + "/children/10/temperatures").header("X-API-Key","test-key")).andExpect(status().isForbidden());
        when(members.find(7L,10L)).thenReturn(null);
        mvc.perform(get(BASE + "/children/10/temperatures").header("X-API-Key","test-key")).andExpect(status().isForbidden());
    }

    @Test void accountWideGrantsStillRequireCurrentPlatformAuthorityAndCannotChangeCredentials() throws Exception {
        grant(true, Set.of("GET:/admin/system-info", "PUT:/auth/me/password"));
        mvc.perform(get(BASE + "/admin/system-info").header("X-API-Key","test-key")).andExpect(status().isForbidden());
        when(users.authorities(7L)).thenReturn(Set.of("SYSTEM_ADMIN","SYSTEM_INFO_READ"));
        when(users.principal(7L)).thenReturn(new CurrentUser(7L, "issuer", Set.of("SYSTEM_ADMIN")));
        mvc.perform(get(BASE + "/admin/system-info").header("X-API-Key","test-key")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/auth/me/password").header("X-API-Key","test-key")).andExpect(status().isForbidden());
        mvc.perform(put(BASE + "/auth/me/password").header("X-API-Key","test-key")).andExpect(status().isForbidden());
        assertThat(mapping.getHandlerMethods().keySet()).noneMatch(m -> m.getPatternValues().contains(BASE + "/auth/me/password"));
        mvc.perform(get(BASE + "/admin/system-info").header("Authorization","Bearer user-token")).andExpect(status().isUnauthorized());
    }
}
