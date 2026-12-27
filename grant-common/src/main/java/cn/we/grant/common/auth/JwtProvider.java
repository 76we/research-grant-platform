package cn.we.grant.common.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtProvider {

    @Value("${rms.jwt.secret}")
    private String secret;

    @Value("${rms.jwt.expire-days}")
    private long expireDays;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String create(Long uid) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .id(String.valueOf(uid))          // Claims 里只放 uid，不放角色与权限
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireDays * 86400000L))
                .signWith(key())
                .compact();
    }

    public Long parseUid(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token);
        return Long.valueOf(jws.getPayload().getId());
    }
}
