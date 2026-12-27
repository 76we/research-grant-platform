package cn.we.grant.common.mapper;

import cn.we.grant.common.entity.SysMenu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    @Select("""
            SELECT m.id, m.parent_id, m.title, m.perm, m.path, m.sort, m.deleted
            FROM sys_menu m
            JOIN sys_role_menu rm ON m.id = rm.menu_id
            WHERE rm.role_id = #{roleId} AND m.deleted = 0
            ORDER BY m.parent_id, m.sort
            """)
    List<SysMenu> selectByRoleId(@Param("roleId") Long roleId);
}
