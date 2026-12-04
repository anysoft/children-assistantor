package com.familygrowth.integration.feishu;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.common.exception.DataConflictException;
import com.familygrowth.common.util.SecureTokenUtils;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.user.entity.FeishuBindCode;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.mapper.FeishuBindCodeMapper;
import com.familygrowth.system.user.mapper.SysUserMapper;
import com.familygrowth.system.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FeishuBindingService {
    private static final int CODE_LENGTH = 16;
    private final FeishuBindCodeMapper codes;
    private final SysUserMapper users;
    private final UserAccountService accounts;
    private final AuditService audit;

    @Transactional
    public FeishuBindCodeView createCode() {
        long userId = SecurityUtils.currentUser().id();
        LocalDateTime now = LocalDateTime.now();
        FeishuBindCode consumed = new FeishuBindCode();
        consumed.setConsumedAt(now);
        codes.update(consumed, new UpdateWrapper<FeishuBindCode>()
                .eq("user_id", userId)
                .isNull("consumed_at"));
        String raw = SecureTokenUtils.random().substring(0, CODE_LENGTH).toUpperCase(Locale.ROOT);
        FeishuBindCode code = new FeishuBindCode();
        code.setUserId(userId);
        code.setCodeHash(SecureTokenUtils.sha256(normalize(raw)));
        code.setExpiresAt(now.plusMinutes(10));
        code.setCreatedAt(now);
        codes.insert(code);
        audit.record("CREATE_FEISHU_BIND_CODE", "SYS_USER", userId, null, "expiresAt=" + code.getExpiresAt());
        return new FeishuBindCodeView(raw, code.getExpiresAt(), "在已授权群中发送 /fg bind " + raw);
    }

    @Transactional
    public String bind(String openId, String rawCode) {
        if (!StringUtils.hasText(openId) || !StringUtils.hasText(rawCode)) {
            throw new BusinessException("绑定参数不完整");
        }
        FeishuBindCode code = codes.selectOne(new LambdaQueryWrapper<FeishuBindCode>()
                .eq(FeishuBindCode::getCodeHash, SecureTokenUtils.sha256(normalize(rawCode)))
                .last("LIMIT 1 FOR UPDATE"));
        LocalDateTime now = LocalDateTime.now();
        if (code == null || code.getConsumedAt() != null || !code.getExpiresAt().isAfter(now)) {
            throw new BusinessException("绑定码无效或已过期，请在 Web 端重新生成");
        }
        SysUser occupied = accounts.findByFeishuOpenId(openId);
        if (occupied != null && !occupied.getId().equals(code.getUserId())) {
            throw new DataConflictException("该飞书账号已绑定其他站内账号");
        }
        accounts.principal(code.getUserId());
        SysUser user = accounts.get(code.getUserId());
        user.setFeishuOpenId(openId);
        try {
            users.updateById(user);
        } catch (DuplicateKeyException duplicate) {
            throw new DataConflictException("该飞书账号已绑定其他站内账号");
        }
        code.setConsumedAt(now);
        codes.updateById(code);
        audit.recordAs(user.getId(), "BIND_FEISHU", "SYS_USER", user.getId(), null, "verifiedBy=ONE_TIME_CODE");
        return "飞书账号已安全绑定到 children-assistantor 用户 " + user.getUsername() + "。";
    }

    private String normalize(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
