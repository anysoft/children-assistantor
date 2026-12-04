package com.familygrowth.system.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familygrowth.system.user.entity.SysUser;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface SysUserMapper extends BaseMapper<SysUser> {
    @Select("""
        SELECT r.role_code FROM sys_role r
        JOIN sys_user_role ur ON ur.role_id = r.id
        WHERE ur.user_id = #{userId} AND r.status = 'ACTIVE' AND r.deleted = 0
        """)
    List<String> selectRoleCodes(long userId);

    @Select("""
        SELECT DISTINCT p.permission_code FROM sys_permission p
        JOIN sys_role_permission rp ON rp.permission_id = p.id
        JOIN sys_user_role ur ON ur.role_id = rp.role_id
        JOIN sys_role r ON r.id = ur.role_id
        WHERE ur.user_id = #{userId} AND r.status = 'ACTIVE' AND r.deleted = 0
          AND p.status = 'ACTIVE' AND p.deleted = 0
        """)
    List<String> selectPermissionCodes(long userId);
}
