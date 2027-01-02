package cn.we.grant.common.aop;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

/**
 * 幂等切面：Redis SETNX 占位，业务失败释放 key 允许重试，成功保留 key 防重放。
 * Order 值小于事务切面默认顺序（LOWEST_PRECEDENCE），保证占位先于事务开启。
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class IdempotentAspect {

    private static final String HEADER = "Idempotency-Key";
    private static final String PREFIX = "rms:idem:";

    private final RedisTemplate<String, Object> redisTemplate;

    public IdempotentAspect(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint pjp, Idempotent idempotent) throws Throwable {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "缺少请求上下文");
        }
        HttpServletRequest request = attrs.getRequest();
        String idemKey = request.getHeader(HEADER);
        if (idemKey == null || idemKey.isBlank()) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "缺少 " + HEADER + " 请求头");
        }

        // 按 uid 隔离，避免不同用户恰好使用相同 UUID 时互相拦截
        Object uid = request.getAttribute("uid");
        String key = PREFIX + (uid == null ? "anon" : uid) + ":" + idemKey;

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", Duration.ofSeconds(idempotent.ttlSeconds()));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException(ResultCode.DUPLICATE);
        }

        try {
            return pjp.proceed();
        } catch (Throwable t) {
            try {
                redisTemplate.delete(key); // 业务失败释放，否则用户几分钟内无法重试
            } catch (Exception ex) {
                log.warn("释放幂等键失败，key={}", key, ex); // 不能让清理异常掩盖业务异常
            }
            throw t;
        }
    }
}
