package com.familygrowth.system.apikey.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.exception.*;
import com.familygrowth.common.util.SecureTokenUtils;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.apikey.ApiKeyScope;
import com.familygrowth.system.apikey.dto.CreateApiKeyRequest;
import com.familygrowth.system.apikey.entity.ApiKey;
import com.familygrowth.system.apikey.mapper.ApiKeyMapper;
import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.apikey.vo.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApiKeyService {
    private final ApiKeyMapper mapper;
    private final UserAccountService users;
    private final ChildPermissionService permissions;
    private final ChildService children;
    private final AuditService audit;
    private final Clock clock;

    public List<ApiKeyView> list() {
        long userId = browserUserId();
        return mapper.selectList(new LambdaQueryWrapper<ApiKey>().eq(ApiKey::getUserId, userId)
                .orderByDesc(ApiKey::getCreatedAt)).stream().map(k -> ApiKeyView.of(k, clock.instant())).toList();
    }

    @Transactional
    public CreatedApiKey create(CreateApiKeyRequest request) {
        long userId = browserUserId();
        var scopes = new TreeSet<ApiKeyScope>();
        for (String code : request.scopes()) {
            try { scopes.add(ApiKeyScope.valueOf(code)); }
            catch (IllegalArgumentException e) { throw new BusinessException("未知 API Key 权限: " + code); }
        }
        for (long childId : request.childIds()) {
            for (ApiKeyScope scope : scopes) permissions.require(userId, childId, scope.action());
            children.get(childId);
        }
        LocalDateTime now = now();
        String prefix = "ca_" + SecureTokenUtils.random().substring(0, 16);
        String secret = prefix + "." + SecureTokenUtils.random();
        ApiKey key = new ApiKey();
        key.setUserId(userId);
        key.setName(request.name().trim());
        key.setPrefix(prefix);
        key.setTokenHash(SecureTokenUtils.sha256(secret));
        key.setScopes(scopes.stream().map(Enum::name).collect(Collectors.joining(",")));
        key.setChildIds(request.childIds().stream().sorted().map(String::valueOf).collect(Collectors.joining(",")));
        key.setCreatedAt(now);
        key.setExpiresAt(now.plusDays(request.expiresInDays() == null ? 90 : request.expiresInDays()));
        mapper.insert(key);
        audit.record("API_KEY_CREATE", "API_KEY", key.getId(), null,
                "scopes=" + key.getScopes() + ";childIds=" + key.getChildIds());
        return new CreatedApiKey(ApiKeyView.of(key, clock.instant()), secret);
    }

    @Transactional
    public void revoke(long id) {
        long userId = browserUserId();
        ApiKey key = mapper.selectOne(new LambdaQueryWrapper<ApiKey>()
                .eq(ApiKey::getId, id).eq(ApiKey::getUserId, userId));
        if (key == null) throw new ResourceNotFoundException("API Key", id);
        if (mapper.update(null, new LambdaUpdateWrapper<ApiKey>().eq(ApiKey::getId, id)
                .eq(ApiKey::getUserId, userId).isNull(ApiKey::getRevokedAt)
                .set(ApiKey::getRevokedAt, now())) > 0) {
            audit.record("API_KEY_REVOKE", "API_KEY", id, null, "revoked");
        }
    }

    public AuthenticatedApiKey authenticate(String secret, String peerIp) {
        if (secret == null || !secret.matches("ca_[A-Za-z0-9_-]{16}\\.[A-Za-z0-9_-]{43}")) {
            throw invalid();
        }
        ApiKey key = mapper.selectOne(new LambdaQueryWrapper<ApiKey>()
                .eq(ApiKey::getTokenHash, SecureTokenUtils.sha256(secret)));
        LocalDateTime now = now();
        if (key == null || key.getRevokedAt() != null || !key.getExpiresAt().isAfter(now)) throw invalid();
        var user = users.get(key.getUserId());
        if (!"ACTIVE".equals(user.getStatus())) throw invalid();
        ApiKeyContext context;
        try {
            Set<String> scopes = Arrays.stream(key.getScopes().split(","))
                    .map(ApiKeyScope::valueOf).map(Enum::name).collect(Collectors.toSet());
            Set<Long> childIds = Arrays.stream(key.getChildIds().split(",")).map(Long::valueOf).collect(Collectors.toSet());
            context = new ApiKeyContext(key.getId(), key.getName(), scopes, childIds);
        } catch (IllegalArgumentException e) { throw invalid(); }
        // Conditional update closes the select/revoke race; never update revokedAt from a stale entity.
        int used = mapper.update(null, new LambdaUpdateWrapper<ApiKey>().eq(ApiKey::getId, key.getId())
                .isNull(ApiKey::getRevokedAt).gt(ApiKey::getExpiresAt, now)
                .set(ApiKey::getLastUsedAt, now).set(ApiKey::getLastUsedIp, peerIp));
        if (used != 1) throw invalid();
        return new AuthenticatedApiKey(new CurrentUser(user.getId(), user.getUsername(), Set.of()), context);
    }

    private long browserUserId() {
        if (SecurityUtils.apiKeyOrNull() != null) throw new ForbiddenException("请使用登录会话管理 API Key");
        return SecurityUtils.currentUser().id();
    }

    private LocalDateTime now() { return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC); }
    private UnauthorizedException invalid() { return new UnauthorizedException("API Key 无效、已过期或已撤销"); }
    public record AuthenticatedApiKey(CurrentUser user, ApiKeyContext context) {}
}
