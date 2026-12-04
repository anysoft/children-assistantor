package com.familygrowth.system.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.mapper.SysUserMapper;
import com.familygrowth.system.user.vo.UserView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.util.*;

@Service
@RequiredArgsConstructor
public class UserAccountService {
    private final SysUserMapper mapper;
    public SysUser get(long id) { SysUser user = mapper.selectById(id); if (user == null) throw new ResourceNotFoundException("用户", id); return user; }
    public SysUser findByLogin(String login) {
        if (!StringUtils.hasText(login)) return null;
        return mapper.selectOne(new LambdaQueryWrapper<SysUser>().and(w -> w.eq(SysUser::getUsername, login)
                .or().eq(SysUser::getPhone, login).or().eq(SysUser::getEmail, login)).last("LIMIT 1"));
    }
    public SysUser findByFeishuOpenId(String openId) {
        if (!StringUtils.hasText(openId)) return null;
        return mapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getFeishuOpenId, openId).last("LIMIT 1"));
    }
    public Set<String> roles(long userId) { return Set.copyOf(mapper.selectRoleCodes(userId)); }
    public Set<String> authorities(long userId) {
        Set<String> result = new HashSet<>(mapper.selectRoleCodes(userId));
        result.addAll(mapper.selectPermissionCodes(userId));
        return Set.copyOf(result);
    }
    public CurrentUser principal(long userId) {
        SysUser user = get(userId);
        if (!"ACTIVE".equals(user.getStatus())) throw new UnauthorizedException("账号已停用");
        return new CurrentUser(user.getId(), user.getUsername(), roles(userId));
    }
    public UserView view(long id) { SysUser user = get(id); return UserView.of(user, roles(id)); }
}
