package cn.we.grant.common.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 幂等注解：要求请求头带 Idempotency-Key，Redis SETNX 占位防网络重试导致重复提交 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
    int ttlSeconds() default 300;
}
