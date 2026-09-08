package com.familygrowth.system.rbac.entity;import com.baomidou.mybatisplus.annotation.TableName;import com.familygrowth.common.entity.BaseEntity;import lombok.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("sys_role") public class SysRole extends BaseEntity {private String roleCode;private String roleName;private String description;}
