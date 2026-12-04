package com.familygrowth.system.apikey;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.config.JsonIdConfig;
import com.familygrowth.common.exception.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.apikey.dto.CreateApiKeyRequest;
import com.familygrowth.system.apikey.entity.ApiKey;
import com.familygrowth.system.apikey.mapper.ApiKeyMapper;
import com.familygrowth.system.apikey.service.ApiKeyService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.service.UserAccountService;
import org.junit.jupiter.api.*;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Exercise the real MyBatis mapper and conditional SQL with an isolated in-memory database. */
class ApiKeyServiceTest {
    static final Instant NOW = Instant.parse("2026-12-05T00:00:00Z");
    ApiKeyMapper mapper;
    ApiKeyService service;
    UserAccountService users;
    ChildPermissionService permissions;
    AuditService audit;
    JdbcTemplate db;

    @BeforeEach void setUp() throws Exception {
        var source = new DriverManagerDataSource("jdbc:h2:mem:apikey-" + UUID.randomUUID() + ";MODE=MySQL", "sa", "");
        // Keep one database alive for the test without using any application database or credentials.
        source.setUrl(source.getUrl() + ";DB_CLOSE_DELAY=-1");
        db = new JdbcTemplate(source);
        db.execute("CREATE TABLE auth_api_key (id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, name VARCHAR(64) NOT NULL, "
                + "prefix VARCHAR(32) NOT NULL, token_hash CHAR(64) UNIQUE NOT NULL, scopes TEXT NOT NULL, "
                + "child_ids CLOB NOT NULL, expires_at TIMESTAMP(3) NOT NULL, revoked_at TIMESTAMP(3), "
                + "created_at TIMESTAMP(3) NOT NULL, last_used_at TIMESTAMP(3), last_used_ip VARCHAR(64))");
        var config = new MybatisConfiguration();
        config.setMapUnderscoreToCamelCase(true);
        config.addMapper(ApiKeyMapper.class);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setConfiguration(config);
        mapper = new SqlSessionTemplate(factory.getObject()).getMapper(ApiKeyMapper.class);
        users = mock(UserAccountService.class);
        permissions = mock(ChildPermissionService.class);
        audit = mock(AuditService.class);
        service = new ApiKeyService(mapper, users, permissions, mock(ChildService.class), audit,
                Clock.fixed(NOW, ZoneOffset.UTC));
        login(7L);
        SysUser user = new SysUser(); user.setId(7L); user.setUsername("parent"); user.setStatus("ACTIVE");
        when(users.get(7L)).thenReturn(user);
    }

    @AfterEach void cleanUp() {
        SecurityContextHolder.clearContext();
        db.execute("DROP ALL OBJECTS");
    }

    @Test void creationStoresOnlyDigestAndReturnsSecretOnceWithExplicitScope() {
        var created = service.create(request(Set.of("CHILD_READ", "DAILY_WRITE"), Set.of(101L, 102L)));
        assertThat(created.secret()).matches("ca_[A-Za-z0-9_-]{16}\\.[A-Za-z0-9_-]{43}");
        assertThat(created.apiKey().name()).isEqualTo("care agent");
        assertThat(created.apiKey().expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(90)));
        assertThat(created.apiKey().createdAt()).isEqualTo(NOW);
        assertThat(created.apiKey().status()).isEqualTo("ACTIVE");
        ApiKey row = mapper.selectById(created.apiKey().id());
        assertThat(row.getTokenHash()).hasSize(64).doesNotContain(created.secret());
        assertThat(row.getPrefix()).isEqualTo(created.apiKey().prefix());
        assertThat(row.getChildIds()).isEqualTo("101,102");
        for (long id : Set.of(101L, 102L)) {
            verify(permissions).require(7L, id, ChildAction.VIEW_PROFILE);
            verify(permissions).require(7L, id, ChildAction.MANAGE_DAILY);
        }
        String json = JsonMapper.builder().addModule(new JsonIdConfig().browserSafeIdentifiers()).build()
                .writeValueAsString(service.list());
        assertThat(json).doesNotContain(created.secret(), "tokenHash", "secret");
        assertThat(json).contains("\"101\"", "\"102\"", "2026-12-05T00:00:00Z");
        assertThat(created.toString()).doesNotContain(created.secret());
        verify(audit).record(eq("API_KEY_CREATE"), eq("API_KEY"), eq(row.getId()), isNull(), anyString());
    }

    @Test void validKeyAuthenticatesWithoutPlatformAuthorityAndTracksPeerIp() {
        var created = service.create(request(Set.of("DAILY_READ"), Set.of(101L)));
        var authenticated = service.authenticate(created.secret(), "127.0.0.8");
        assertThat(authenticated.user().id()).isEqualTo(7L);
        assertThat(authenticated.user().platformRoles()).isEmpty();
        assertThat(authenticated.context().scopes()).containsExactly("DAILY_READ");
        assertThat(authenticated.context().childIds()).containsExactly(101L);
        ApiKey row = mapper.selectById(created.apiKey().id());
        assertThat(row.getLastUsedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(row.getLastUsedIp()).isEqualTo("127.0.0.8");
        verify(users, never()).roles(anyLong());
        verify(users, never()).authorities(anyLong());
    }

    @Test void revokedKeyNeverAuthenticatesAndRevokingIsIdempotent() {
        var created = service.create(request(Set.of("CHILD_READ"), Set.of(101L)));
        service.revoke(created.apiKey().id());
        service.revoke(created.apiKey().id());
        assertThat(service.list().getFirst().status()).isEqualTo("REVOKED");
        assertThatThrownBy(() -> service.authenticate(created.secret(), "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
        verify(audit, times(1)).record(eq("API_KEY_REVOKE"), eq("API_KEY"), eq(created.apiKey().id()), isNull(), anyString());
    }

    @Test void expiredKeyIsRejectedAtExactExpirationInstant() {
        var created = service.create(request(Set.of("CHILD_READ"), Set.of(101L)));
        db.update("UPDATE auth_api_key SET expires_at=? WHERE id=?", LocalDateTime.ofInstant(NOW, ZoneOffset.UTC), created.apiKey().id());
        assertThat(service.list().getFirst().status()).isEqualTo("EXPIRED");
        assertThatThrownBy(() -> service.authenticate(created.secret(), "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test void revocationBetweenLookupAndUsageUpdateRejectsAuthentication() {
        var created = service.create(request(Set.of("CHILD_READ"), Set.of(101L)));
        SysUser user = users.get(7L);
        when(users.get(7L)).thenAnswer(invocation -> {
            db.update("UPDATE auth_api_key SET revoked_at=? WHERE id=?",
                    LocalDateTime.ofInstant(NOW, ZoneOffset.UTC), created.apiKey().id());
            return user;
        });
        assertThatThrownBy(() -> service.authenticate(created.secret(), "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
        assertThat(mapper.selectById(created.apiKey().id()).getLastUsedAt()).isNull();
        assertThat(service.list().getFirst().status()).isEqualTo("REVOKED");
    }

    @Test void disabledAccountAndWrongSecretsAreRejected() {
        var created = service.create(request(Set.of("CHILD_READ"), Set.of(101L)));
        users.get(7L).setStatus("DISABLED");
        assertThatThrownBy(() -> service.authenticate(created.secret(), "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.authenticate(created.apiKey().prefix() + "." + "x".repeat(43), "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.authenticate("not-a-key", "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test void anotherAccountCannotListOrRevokeKey() {
        var created = service.create(request(Set.of("CHILD_READ"), Set.of(101L)));
        login(8L);
        assertThat(service.list()).isEmpty();
        assertThatThrownBy(() -> service.revoke(created.apiKey().id())).isInstanceOf(ResourceNotFoundException.class);
        assertThat(mapper.selectById(created.apiKey().id()).getRevokedAt()).isNull();
    }

    @Test void cannotDelegateScopesOutsideCurrentChildPermission() {
        doThrow(new ForbiddenException("no write access")).when(permissions).require(7L, 101L, ChildAction.MANAGE_DAILY);
        assertThatThrownBy(() -> service.create(request(Set.of("DAILY_WRITE"), Set.of(101L))))
                .isInstanceOf(ForbiddenException.class);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM auth_api_key", Long.class)).isZero();
        assertThatThrownBy(() -> service.create(request(Set.of("ADMIN"), Set.of(101L))))
                .isInstanceOf(BusinessException.class);
    }

    @Test void keyIdentityCannotManageCredentials() {
        var token = new UsernamePasswordAuthenticationToken(new CurrentUser(7L, "parent", Set.of()), null, List.of());
        token.setDetails(new com.familygrowth.system.apikey.security.ApiKeyContext(1L, "agent", Set.of("CHILD_READ"), Set.of(101L)));
        SecurityContextHolder.getContext().setAuthentication(token);
        assertThatThrownBy(service::list).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.create(request(Set.of("CHILD_READ"), Set.of(101L))))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.revoke(1L)).isInstanceOf(ForbiddenException.class);
    }

    @Test void allOperationsFitAndEditingTheSameKeyNarrowsTheNextRequest() {
        var codes = new TreeSet<String>();
        var authorities = new HashSet<String>();
        for (var op : com.familygrowth.system.apikey.catalog.AgentOperations.all()) {
            codes.add(op.code());
            authorities.addAll(op.authorities());
        }
        when(users.authorities(7L)).thenReturn(authorities);
        var full = service.create(new CreateApiKeyRequest("assistant", codes, Set.of(), 90, true));
        assertThat(service.authenticate(full.secret(), "localhost").context().scopes()).isEqualTo(codes);
        assertThat(full.apiKey().accountWide()).isTrue();
        var narrower = new com.familygrowth.system.apikey.dto.ApiKeyPermissions(Set.of("CHILD_READ"), Set.of(101L), false);
        login(8L);
        assertThatThrownBy(() -> service.updatePermissions(full.apiKey().id(), narrower)).isInstanceOf(ResourceNotFoundException.class);
        login(7L);
        service.updatePermissions(full.apiKey().id(), narrower);
        var effective = service.authenticate(full.secret(), "localhost").context();
        assertThat(effective.accountWide()).isFalse();
        assertThat(effective.childIds()).containsExactly(101L);
        assertThat(effective.scopes()).containsExactly("CHILD_READ");
    }

    @Test void scopeValidationRejectsReservedOperationsAndImplicitAccountAccess() {
        assertThatThrownBy(() -> service.create(new CreateApiKeyRequest("agent", Set.of("PUT:/auth/me/password"),
                Set.of(), 90, true))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.create(new CreateApiKeyRequest("agent", Set.of("GET:/notifications"),
                Set.of(101L), 90, false))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.create(new CreateApiKeyRequest("agent", Set.of("GET:/admin/users"),
                Set.of(), 90, true))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.create(new CreateApiKeyRequest("agent", Set.of("CHILD_READ"),
                Set.of(), 90, false))).isInstanceOf(BusinessException.class);
    }

    private CreateApiKeyRequest request(Set<String> scopes, Set<Long> childIds) {
        return new CreateApiKeyRequest(" care agent ", scopes, childIds, null);
    }

    private void login(long id) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new CurrentUser(id, "parent", Set.of()), null, List.of()));
    }
}
