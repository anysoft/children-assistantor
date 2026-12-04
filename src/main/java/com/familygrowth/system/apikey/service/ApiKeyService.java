package com.familygrowth.system.apikey.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.exception.*;
import com.familygrowth.common.util.SecureTokenUtils;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.apikey.ApiKeyScope;
import com.familygrowth.system.apikey.catalog.AgentOperations;
import com.familygrowth.system.apikey.dto.ApiKeyPermissions;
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
        var grants = validateGrants(userId, new ApiKeyPermissions(request.scopes(), request.childIds(), request.accountWide()));
        LocalDateTime now = now();
        String prefix = "ca_" + SecureTokenUtils.random().substring(0, 16);
        String secret = prefix + "." + SecureTokenUtils.random();
        ApiKey key = new ApiKey();
        key.setUserId(userId);
        key.setName(request.name().trim());
        key.setPrefix(prefix);
        key.setTokenHash(SecureTokenUtils.sha256(secret));
        key.setScopes(grants.scopes());
        key.setChildIds(grants.children());
        key.setCreatedAt(now);
        key.setExpiresAt(now.plusDays(request.expiresInDays() == null ? 90 : request.expiresInDays()));
        mapper.insert(key);
        audit.record("API_KEY_CREATE", "API_KEY", key.getId(), null,
                "scopes=" + key.getScopes() + ";childIds=" + key.getChildIds());
        return new CreatedApiKey(ApiKeyView.of(key, clock.instant()), secret);
    }

    public List<ApiKeyScope.ScopeView> options() {
        var authorities = users.authorities(browserUserId());
        var result = new ArrayList<ApiKeyScope.ScopeView>();
        for (var scope : ApiKeyScope.values()) {
            var roles = Arrays.stream(com.familygrowth.member.enums.ChildMemberRole.values())
                    .filter(role -> permissions.can(role, scope.action())).map(Enum::name).collect(Collectors.toSet());
            result.add(scope.view(roles));
        }
        AgentOperations.all().stream().filter(op -> op.available(authorities)).map(AgentOperations.Operation::view)
                .forEach(result::add);
        return result;
    }

    private record Grants(String scopes, String children) {}

    private Grants validateGrants(long userId, ApiKeyPermissions request) {
        if (request.accountWide() != request.childIds().isEmpty())
            throw new BusinessException("指定儿童时至少选择一位儿童；账号范围不接受儿童列表");
        var legacy = EnumSet.noneOf(ApiKeyScope.class);
        Set<String> platform = null;
        for (String code : request.scopes()) {
            var op = AgentOperations.get(code);
            if (op != null) {
                if (!op.authorities().isEmpty() && platform == null) platform = users.authorities(userId);
                if (!op.authorities().isEmpty() && !op.available(platform) || op.accountOnly() && !request.accountWide())
                    throw new ForbiddenException("所选范围无法授权操作：" + op.label());
                continue;
            }
            try { legacy.add(ApiKeyScope.valueOf(code)); }
            catch (IllegalArgumentException e) { throw new BusinessException("未知 API Key 权限"); }
        }
        for (long childId : request.childIds()) {
            for (var scope : legacy) permissions.require(userId, childId, scope.action());
            if (legacy.isEmpty() && permissions.find(userId, childId) == null)
                throw new ForbiddenException("无权访问该儿童资源");
            children.get(childId);
        }
        return new Grants(String.join(",", new TreeSet<>(request.scopes())), request.accountWide() ? "*" :
                request.childIds().stream().sorted().map(String::valueOf).collect(Collectors.joining(",")));
    }

    @Transactional
    public void updatePermissions(long id, ApiKeyPermissions request) {
        long userId = browserUserId();
        var key = mapper.selectOne(new LambdaQueryWrapper<ApiKey>().eq(ApiKey::getId, id).eq(ApiKey::getUserId, userId));
        if (key == null) throw new ResourceNotFoundException("API Key", id);
        var grants = validateGrants(userId, request);
        if (mapper.update(null, new LambdaUpdateWrapper<ApiKey>().eq(ApiKey::getId, id).eq(ApiKey::getUserId, userId)
                .isNull(ApiKey::getRevokedAt).gt(ApiKey::getExpiresAt, now()).set(ApiKey::getScopes, grants.scopes())
                .set(ApiKey::getChildIds, grants.children())) != 1)
            throw new BusinessException("仅可调整有效密钥的授权");
        audit.record("API_KEY_PERMISSIONS", "API_KEY", id, null, "scopes=" + grants.scopes() + ";childIds=" + grants.children());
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
            Set<String> scopes = Set.copyOf(Arrays.asList(key.getScopes().split(",")));
            context = new ApiKeyContext(key.getId(), key.getName(), scopes, key.assignedChildren(), key.accountWide());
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
