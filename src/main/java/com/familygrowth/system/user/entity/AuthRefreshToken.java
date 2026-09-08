package com.familygrowth.system.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("auth_refresh_token")
public class AuthRefreshToken {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String tokenHash;
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private String createdIp;
    private LocalDateTime createdAt;
}
