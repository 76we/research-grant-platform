package cn.we.grant.app.auth;

import cn.we.grant.common.auth.JwtProvider;
import cn.we.grant.common.auth.RedisSessionService;
import cn.we.grant.common.auth.SessionInfo;
import cn.we.grant.common.entity.SysMenu;
import cn.we.grant.common.entity.SysRole;
import cn.we.grant.common.entity.SysUser;
import cn.we.grant.common.entity.SysUserRole;
import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.mapper.SysMenuMapper;
import cn.we.grant.common.mapper.SysRoleMapper;
import cn.we.grant.common.mapper.SysUserMapper;
import cn.we.grant.common.mapper.SysUserRoleMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthBiz {

    private static final String LOGIN_LIMIT_PREFIX = "rms:login:limit:";
    private static final Duration LOGIN_LIMIT_TTL = Duration.ofSeconds(2);

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedisSessionService sessionService;
    private final JwtProvider jwtProvider;

    public AuthBiz(SysUserMapper userMapper,
                   SysUserRoleMapper userRoleMapper,
                   SysRoleMapper roleMapper,
                   SysMenuMapper menuMapper,
                   StringRedisTemplate stringRedisTemplate,
                   RedisSessionService sessionService,
                   JwtProvider jwtProvider) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sessionService = sessionService;
        this.jwtProvider = jwtProvider;
    }

    public LoginVO login(String account, String password) {
        // 1. Redis SETNX 防暴刷：2 秒内同一账号只允许一次登录尝试
        Boolean locked = stringRedisTemplate.opsForValue()
                .setIfAbsent(LOGIN_LIMIT_PREFIX + account, "1", LOGIN_LIMIT_TTL);
        if (!Boolean.TRUE.equals(locked)) {
            throw new BizException(42900, "操作过于频繁，请稍后再试");
        }

        // 2. 账号支持工号 / 手机号 / 身份证号三选一
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .and(w -> w.eq(SysUser::getJobNo, account)
                        .or().eq(SysUser::getPhone, account)
                        .or().eq(SysUser::getIdCardNo, account)));
        if (user == null) {
            throw new BizException(40100, "账号或密码错误");
        }
        if ("disable".equals(user.getStatus())) {
            throw new BizException(40300, "账号已禁用");
        }

        // 3. MD5(password + salt) 比对
        String expected = DigestUtils.md5DigestAsHex((password + user.getSalt()).getBytes(StandardCharsets.UTF_8));
        if (!expected.equalsIgnoreCase(user.getPasswordHash())) {
            throw new BizException(40100, "账号或密码错误");
        }

        // 4. 装载角色，取主角色（is_main=1）
        List<SysUserRole> userRoles = userRoleMapper.selectList(
                Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, user.getId()));
        if (userRoles.isEmpty()) {
            throw new BizException(40300, "账号未分配角色");
        }
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).toList();
        List<SysRole> roles = roleMapper.selectList(
                Wrappers.<SysRole>lambdaQuery().in(SysRole::getId, roleIds));
        SysUserRole main = userRoles.stream()
                .filter(x -> Integer.valueOf(1).equals(x.getIsMain()))
                .findFirst()
                .orElse(userRoles.get(0));
        SysRole curRole = roles.stream()
                .filter(r -> Objects.equals(r.getId(), main.getRoleId()))
                .findFirst()
                .orElseThrow(() -> new BizException(40300, "主角色不存在"));

        // 5. 装载菜单与权限串，写入 Redis 会话（JWT 只放 uid）
        List<SysMenu> menus = menuMapper.selectByRoleId(curRole.getId());
        Set<String> perms = menus.stream()
                .map(SysMenu::getPerm)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        sessionService.save(user.getId(), new SessionInfo(user.getId(), user.getDeptId(),
                curRole.getId(), curRole.getCode(), perms, menus));

        String token = jwtProvider.create(user.getId());
        return new LoginVO(token,
                String.valueOf(user.getId()),
                user.getName(),
                user.getJobNo(),
                String.valueOf(curRole.getId()),
                curRole.getCode(),
                roles,
                menus);
    }
}
