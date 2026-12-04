package com.familygrowth.system.apikey.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("auth_api_key")
public class ApiKey {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String name;
    private String prefix;
    private String tokenHash;
    private String scopes;
    private String childIds;
    public boolean accountWide() { return "*".equals(childIds); }
    public java.util.Set<Long> assignedChildren() {
        if (accountWide()) return java.util.Set.of();
        return java.util.Arrays.stream(childIds.split(",")).map(Long::valueOf)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
    // All timestamps in this table are UTC.
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private LocalDateTime createdAt;
    private LocalDateTime lastUsedAt;
    private String lastUsedIp;
}
