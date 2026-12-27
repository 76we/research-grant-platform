package cn.we.grant.common.auth;

import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.result.ResultCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RedisSessionService {

    private static final Duration SESSION_TTL = Duration.ofDays(7);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public RedisSessionService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(Long uid, SessionInfo session) {
        try {
            stringRedisTemplate.opsForValue().set(
                    LoginInterceptor.SESSION_PREFIX + uid,
                    objectMapper.writeValueAsString(session),
                    SESSION_TTL);
        } catch (JsonProcessingException e) {
            throw new BizException(ResultCode.INTERNAL_ERROR.getCode(), "会话写入失败");
        }
    }

    public SessionInfo get(Long uid) {
        String json = stringRedisTemplate.opsForValue().get(LoginInterceptor.SESSION_PREFIX + uid);
        if (json == null) {
            throw new BizException(40101, "会话已失效，请重新登录");
        }
        try {
            return objectMapper.readValue(json, SessionInfo.class);
        } catch (JsonProcessingException e) {
            throw new BizException(ResultCode.INTERNAL_ERROR.getCode(), "会话解析失败");
        }
    }

    public void delete(Long uid) {
        stringRedisTemplate.delete(LoginInterceptor.SESSION_PREFIX + uid);
    }
}
