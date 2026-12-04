package com.familygrowth.system.auth.service;

import com.familygrowth.common.exception.UnauthorizedException;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.auth.dto.LoginRequest;
import com.familygrowth.system.security.AuthProperties;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.security.JwtService;
import com.familygrowth.system.user.entity.AuthRefreshToken;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.mapper.AuthRefreshTokenMapper;
import com.familygrowth.system.user.mapper.SysUserMapper;
import com.familygrowth.system.user.service.UserAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    @Mock SysUserMapper userMapper;
    @Mock AuthRefreshTokenMapper tokenMapper;
    @Mock UserAccountService users;
    @Mock PasswordEncoder passwords;
    @Mock JwtService jwt;
    @Mock AuditService audit;
    AuthService service;
    SysUser user;

    @BeforeEach void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new AuthService(userMapper, tokenMapper, users, passwords, jwt,
                new AuthProperties("test-secret-with-at-least-thirty-two-bytes", Duration.ofMinutes(15), Duration.ofDays(30)), audit);
        user = new SysUser(); user.setId(7L); user.setUsername("parent"); user.setNickname("家长");
        user.setPasswordHash("bcrypt-hash"); user.setStatus("ACTIVE");
        when(users.principal(7L)).thenReturn(new CurrentUser(7L, "parent", Set.of()));
        when(jwt.createAccessToken(any())).thenReturn("access-token"); when(jwt.expiresInSeconds()).thenReturn(900L);
    }

    @Test void loginSucceedsAndPersistsRotatableRefreshToken() {
        when(users.findByLogin("parent")).thenReturn(user); when(passwords.matches("right-password", "bcrypt-hash")).thenReturn(true);
        var response = service.login(new LoginRequest("parent", "right-password"), request());
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isNotBlank().doesNotContain("bcrypt-hash");
        assertThat(response.user().id()).isEqualTo(7L);
        verify(tokenMapper).insert(argThat((AuthRefreshToken t) -> t.getTokenHash().length() == 64 && t.getExpiresAt().isAfter(LocalDateTime.now().plusDays(29))));
        verify(audit).recordAs(7L, "LOGIN", "SYS_USER", 7L, null, "username=parent");
    }

    @Test void wrongPasswordIsRejectedWithoutIssuingToken() {
        when(users.findByLogin("parent")).thenReturn(user); when(passwords.matches(anyString(), anyString())).thenReturn(false);
        assertThatThrownBy(() -> service.login(new LoginRequest("parent", "wrong"), request()))
                .isInstanceOf(UnauthorizedException.class);
        verify(tokenMapper, never()).insert(any(AuthRefreshToken.class));
    }

    @Test void refreshRevokesOldTokenAndIssuesNewPair() {
        AuthRefreshToken stored = new AuthRefreshToken(); stored.setUserId(7L); stored.setExpiresAt(LocalDateTime.now().plusDays(1));
        stored.setId(70L);
        when(tokenMapper.selectOne(any())).thenReturn(stored); when(tokenMapper.update(any(AuthRefreshToken.class), any())).thenReturn(1); when(users.get(7L)).thenReturn(user);
        var response = service.refresh("old-refresh-token", request());
        assertThat(response.refreshToken()).isNotEqualTo("old-refresh-token");
        verify(tokenMapper).update(any(AuthRefreshToken.class), any()); verify(tokenMapper).insert(any(AuthRefreshToken.class));
    }

    @Test void concurrentlyConsumedRefreshTokenIsRejected() {
        AuthRefreshToken stored = new AuthRefreshToken(); stored.setId(70L); stored.setUserId(7L); stored.setExpiresAt(LocalDateTime.now().plusDays(1));
        when(tokenMapper.selectOne(any())).thenReturn(stored); when(tokenMapper.update(any(AuthRefreshToken.class), any())).thenReturn(0);
        assertThatThrownBy(() -> service.refresh("already-consumed", request())).isInstanceOf(UnauthorizedException.class);
        verify(tokenMapper, never()).insert(any(AuthRefreshToken.class));
    }

    @Test void expiredRefreshTokenIsRejected() {
        AuthRefreshToken stored = new AuthRefreshToken(); stored.setUserId(7L); stored.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(tokenMapper.selectOne(any())).thenReturn(stored);
        assertThatThrownBy(() -> service.refresh("expired", request())).isInstanceOf(UnauthorizedException.class);
        verify(tokenMapper, never()).insert(any(AuthRefreshToken.class));
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest(); request.setRemoteAddr("127.0.0.1"); return request;
    }
}
