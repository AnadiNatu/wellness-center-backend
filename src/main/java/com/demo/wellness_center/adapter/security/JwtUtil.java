package com.demo.wellness_center.adapter.security;

import com.demo.wellness_center.domain.models.User;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtUtil {
    public static final String ACCESS = "access";
    public static final String REFRESH = "refresh";

    private final SecretKey key;
    private final long accessMs;
    private final long refreshMs;
    private final StringRedisTemplate redis;

    // Keys.hmacShaKeyFor rejects secrets shorter than 32 bytes, so a weak JWT_SECRET stops the app at startup.
    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.access-minutes:15}") long accessMinutes,
                   @Value("${app.jwt.refresh-days:7}") long refreshDays,
                   StringRedisTemplate redis) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessMs = Duration.ofMinutes(accessMinutes).toMillis();
        this.refreshMs = Duration.ofDays(refreshDays).toMillis();
        this.redis = redis;
    }

    public long accessSeconds() { return accessMs / 1000; }

    public long refreshSeconds() { return refreshMs / 1000; }

    public String create(User u, String type) {
        long now = System.currentTimeMillis();
        long ttl = ACCESS.equals(type) ? accessMs : refreshMs;
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(u.getId().toString())
                .claim("role", u.getRole().name())
                .claim("type", type)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl))
                .signWith(key)
                .compact();
    }

    /** Validates signature, expiry, token type and revocation. */
    public Claims parse(String token, String type) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            if (!type.equals(c.get("type", String.class)) || isRevoked(c.getId())) {
                throw new GlobalExceptionHandler.UnauthorizedException("Invalid token");
            }
            return c;
        } catch (JwtException | IllegalArgumentException e) {
            throw new GlobalExceptionHandler.UnauthorizedException("Invalid or expired token");
        }
    }

    /**
     * If Redis is down the revocation check is skipped (with a warning) so logged-in users keep working.
     * Trade-off: a token revoked by logout stays usable until it expires while Redis is unavailable.
     */
    private boolean isRevoked(String tokenId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey("revoked:" + tokenId));
        } catch (Exception e) {
            log.warn("Token revocation check skipped, Redis unavailable: {}", e.getClass().getSimpleName());
            return false;
        }
    }

    /** Blacklists a token until it would have expired anyway. Silently ignores bad tokens. */
    public void revoke(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            long ttl = c.getExpiration().getTime() - System.currentTimeMillis();
            if (ttl > 0) {
                redis.opsForValue().set("revoked:" + c.getId(), "1", Duration.ofMillis(ttl));
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // nothing to revoke
        }
    }
}