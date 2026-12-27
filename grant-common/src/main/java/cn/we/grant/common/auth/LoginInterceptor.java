package cn.we.grant.common.auth;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    public static final String SESSION_PREFIX = "rms:session:";
    public static final String ATTR_UID = "uid";

    private final JwtProvider jwtProvider;
    private final StringRedisTemplate stringRedisTemplate;

    public LoginInterceptor(JwtProvider jwtProvider, StringRedisTemplate stringRedisTemplate) {
        this.jwtProvider = jwtProvider;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        Long uid;
        try {
            uid = jwtProvider.parseUid(auth.substring(7));
        } catch (Exception e) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        if (!Boolean.TRUE.equals(stringRedisTemplate.hasKey(SESSION_PREFIX + uid))) {
            throw new BizException(40101, "会话已失效，请重新登录");
        }
        request.setAttribute(ATTR_UID, uid);
        return true;
    }
}
