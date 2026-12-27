package cn.we.grant.app.auth;

import cn.we.grant.common.entity.SysMenu;
import cn.we.grant.common.entity.SysRole;

import java.util.List;

public record LoginVO(
        String token,
        String uid,
        String name,
        String jobNo,
        String curRoleId,
        String curRoleCode,
        List<SysRole> roles,
        List<SysMenu> menus
) {
}
