package com.audionovelashero.api.common.health;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.RedisConnectionCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

    public static final String STATUS_UP = "UP";
    public static final String STATUS_DOWN = "DOWN";

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    public HealthService(JdbcTemplate jdbcTemplate, StringRedisTemplate stringRedisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public HealthResponse checkHealth() {
        String postgresStatus = checkPostgres();
        String redisStatus = checkRedis();

        Map<String, String> components = new LinkedHashMap<>();
        components.put("postgres", postgresStatus);
        components.put("redis", redisStatus);

        String globalStatus = STATUS_UP.equals(postgresStatus) && STATUS_UP.equals(redisStatus)
                ? STATUS_UP
                : STATUS_DOWN;

        return new HealthResponse(globalStatus, Instant.now(), components);
    }

    private String checkPostgres() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return Integer.valueOf(1).equals(result) ? STATUS_UP : STATUS_DOWN;
        } catch (Exception ex) {
            log.warn("PostgreSQL health check failed: {}", ex.getMessage());
            return STATUS_DOWN;
        }
    }

    private String checkRedis() {
        try {
            String pong = stringRedisTemplate.execute(
                    (RedisCallback<String>) RedisConnectionCommands::ping
            );
            return "PONG".equalsIgnoreCase(pong) ? STATUS_UP : STATUS_DOWN;
        } catch (Exception ex) {
            log.warn("Redis health check failed: {}", ex.getMessage());
            return STATUS_DOWN;
        }
    }
}
