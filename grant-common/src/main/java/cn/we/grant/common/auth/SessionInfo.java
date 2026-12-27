package cn.we.grant.common.auth;

import cn.we.grant.common.entity.SysMenu;

import java.util.List;
import java.util.Set;

public record SessionInfo(
        Long curRoleId,
        String curRoleCode,
        Set<String> perms,
        List<SysMenu> menus
) {
}
