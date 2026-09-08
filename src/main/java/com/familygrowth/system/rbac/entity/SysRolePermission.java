package com.familygrowth.system.rbac.entity;import com.baomidou.mybatisplus.annotation.*;import lombok.Data;import java.time.LocalDateTime;
@Data @TableName("sys_role_permission") public class SysRolePermission {@TableId(type=IdType.ASSIGN_ID)private Long id;private Long roleId;private Long permissionId;private LocalDateTime createdAt;private Long createdBy;}
