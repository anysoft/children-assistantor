package com.familygrowth.system.user.vo;

import com.familygrowth.system.user.entity.SysUser;
import java.time.LocalDateTime;
import java.util.Set;

public record UserView(Long id, String username, String phone, String email, String nickname,
        String avatarUrl, String status, LocalDateTime lastLoginAt, Set<String> platformRoles) {
    public static UserView of(SysUser user, Set<String> roles) {
        return new UserView(user.getId(), user.getUsername(), user.getPhone(), user.getEmail(), user.getNickname(),
                user.getAvatarUrl(), user.getStatus(), user.getLastLoginAt(), roles);
    }
}
