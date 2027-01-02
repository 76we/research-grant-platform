package cn.we.grant.common.aop;

import cn.we.grant.common.exception.BizException;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class IdempotentAspectTest {

    private static final String KEY = "rms:idem:2001:uuid-1";

    private RedisTemplate<String, Object> redisTemplate;
    private ValueOperations<String, Object> valueOps;
    private HttpServletRequest request;
    private ProceedingJoinPoint pjp;
    private IdempotentAspect aspect;

    static class Target {
        @Idempotent(ttlSeconds = 60)
        public void run() {
        }
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        request = mock(HttpServletRequest.class);
        pjp = mock(ProceedingJoinPoint.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(request.getHeader("Idempotency-Key")).thenReturn("uuid-1");
        when(request.getAttribute("uid")).thenReturn(2001L);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        aspect = new IdempotentAspect(redisTemplate);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private Idempotent annotation() throws NoSuchMethodException {
        return Target.class.getMethod("run").getAnnotation(Idempotent.class);
    }

    @Test
    void successKeepsKeyToPreventReplay() throws Throwable {
        when(valueOps.setIfAbsent(eq(KEY), eq("1"), eq(Duration.ofSeconds(60)))).thenReturn(true);
        when(pjp.proceed()).thenReturn("ok");

        assertEquals("ok", aspect.around(pjp, annotation()));
        verify(valueOps).setIfAbsent(eq(KEY), eq("1"), eq(Duration.ofSeconds(60)));
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void duplicateKeyRejectsWithoutProceeding() throws Throwable {
        when(valueOps.setIfAbsent(eq(KEY), eq("1"), any(Duration.class))).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> aspect.around(pjp, annotation()));
        assertEquals(40902, ex.getCode());
        verify(pjp, never()).proceed();
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void businessFailureReleasesKeyForRetry() throws Throwable {
        when(valueOps.setIfAbsent(eq(KEY), eq("1"), any(Duration.class))).thenReturn(true);
        when(pjp.proceed()).thenThrow(new BizException(40000, "参数错误"));

        BizException ex = assertThrows(BizException.class, () -> aspect.around(pjp, annotation()));
        assertEquals(40000, ex.getCode());
        verify(redisTemplate).delete(KEY);
    }

    @Test
    void missingHeaderRejectsBeforeRedis() throws NoSuchMethodException {
        when(request.getHeader("Idempotency-Key")).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> aspect.around(pjp, annotation()));
        assertEquals(40000, ex.getCode());
        verifyNoInteractions(valueOps);
    }
}
