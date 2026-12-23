package com.audionovelashero.api.auth.security;

import com.audionovelashero.api.auth.config.RateLimitProperties;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class AuthRateLimitService {

    public static final String KEY_PREFIX = "ratelimit:auth:";

    private static final Logger log = LoggerFactory.getLogger(AuthRateLimitService.class);

    private static final DefaultRedisScript<String> INCREMENT_AND_EXPIRE_SCRIPT = buildScript();

    private final StringRedisTemplate redisTemplate;
    private final RateLimitProperties properties;

    public AuthRateLimitService(StringRedisTemplate redisTemplate, RateLimitProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public RateLimitDecision check(String clientKey) {
        if (!properties.enabled()) {
            return new RateLimitDecision(true, 0L, 0L);
        }

        String normalizedKey = (clientKey == null || clientKey.isBlank()) ? "unknown" : clientKey;
        String redisKey = KEY_PREFIX + normalizedKey;
        long windowSeconds = properties.windowSeconds();

        String rawResult = redisTemplate.execute(
                INCREMENT_AND_EXPIRE_SCRIPT,
                List.of(redisKey),
                String.valueOf(windowSeconds)
        );

        if (rawResult == null || rawResult.isBlank()) {
            log.warn("Rate limit script returned empty result for key '{}'; allowing request (fail-open).", redisKey);
            return new RateLimitDecision(true, 0L, 0L);
        }

        int separator = rawResult.indexOf(':');
        if (separator <= 0 || separator == rawResult.length() - 1) {
            log.warn("Rate limit script returned unexpected payload '{}' for key '{}'; allowing request (fail-open).", rawResult, redisKey);
            return new RateLimitDecision(true, 0L, 0L);
        }

        try {
            long current = Long.parseLong(rawResult.substring(0, separator));
            long ttl = Long.parseLong(rawResult.substring(separator + 1));
            boolean allowed = current <= properties.maxRequests();
            return new RateLimitDecision(allowed, current, Math.max(1L, ttl));
        } catch (NumberFormatException ex) {
            log.warn("Rate limit script returned non-numeric payload '{}' for key '{}'; allowing request (fail-open).", rawResult, redisKey, ex);
            return new RateLimitDecision(true, 0L, 0L);
        }
    }

    private static DefaultRedisScript<String> buildScript() {
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setResultType(String.class);
        script.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                local ttl = redis.call('TTL', KEYS[1])
                if current == 1 or ttl < 0 then
                  redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1]))
                  ttl = tonumber(ARGV[1])
                end
                return tostring(current) .. ':' .. tostring(ttl)
                """);
        return script;
    }
}
