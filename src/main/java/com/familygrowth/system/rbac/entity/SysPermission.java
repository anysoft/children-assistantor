package com.familygrowth.system.rbac.entity;import com.baomidou.mybatisplus.annotation.TableName;import com.familygrowth.common.entity.BaseEntity;import lombok.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("sys_permission") public class SysPermission extends BaseEntity {private String permissionCode;private String permissionName;private String description;}
