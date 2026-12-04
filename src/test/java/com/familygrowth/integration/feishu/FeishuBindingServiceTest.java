package com.familygrowth.integration.feishu;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.user.entity.FeishuBindCode;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.mapper.FeishuBindCodeMapper;
import com.familygrowth.system.user.mapper.SysUserMapper;
import com.familygrowth.system.user.service.UserAccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class FeishuBindingServiceTest {
    @Mock FeishuBindCodeMapper codes;
    @Mock SysUserMapper users;
    @Mock UserAccountService accounts;
    @Mock AuditService audit;
    FeishuBindingService service;

    @BeforeEach void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new FeishuBindingService(codes, users, accounts, audit);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CurrentUser(7L, "parent", Set.of()), null));
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void createsHashedOneTimeCode() {
        var result = service.createCode();
        assertThat(result.code()).hasSize(16);
        assertThat(result.instruction()).contains("/fg bind ").contains(result.code());
        verify(codes).insert(argThat((FeishuBindCode code) -> code.getUserId() == 7L
                && code.getCodeHash().length() == 64 && code.getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(9))));
    }

    @Test void bindsOpenIdOnlyAfterValidCode() {
        FeishuBindCode code = new FeishuBindCode();
        code.setUserId(7L); code.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        SysUser user = new SysUser(); user.setId(7L); user.setUsername("parent"); user.setStatus("ACTIVE");
        when(codes.selectOne(any())).thenReturn(code);
        when(accounts.findByFeishuOpenId("ou_sender")).thenReturn(null);
        when(accounts.principal(7L)).thenReturn(new CurrentUser(7L, "parent", Set.of()));
        when(accounts.get(7L)).thenReturn(user);
        assertThat(service.bind("ou_sender", "ABCDEF0123456789")).contains("parent");
        assertThat(user.getFeishuOpenId()).isEqualTo("ou_sender");
        assertThat(code.getConsumedAt()).isNotNull();
        verify(users).updateById(user); verify(codes).updateById(code);
    }

    @Test void expiredCodeCannotBind() {
        FeishuBindCode code = new FeishuBindCode(); code.setUserId(7L); code.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(codes.selectOne(any())).thenReturn(code);
        assertThatThrownBy(() -> service.bind("ou_sender", "ABCDEF0123456789")).isInstanceOf(BusinessException.class);
        verify(users, never()).updateById(any(SysUser.class));
    }
}
