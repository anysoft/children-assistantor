package com.familygrowth.system.audit.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_audit_log")
public class SysAuditLog {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long operatorUserId;
    private String operatorType;
    private String action;
    private String resourceType;
    private String resourceId;
    private Long childId;
    private String requestMethod;
    private String requestPath;
    private String ip;
    private String result;
    private String detail;
    private LocalDateTime createdAt;
}
