package com.audionovelashero.api.catalog.service;

import com.audionovelashero.api.catalog.dto.FeaturedWorksResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class CatalogCacheService {

    public static final String KEY_FEATURED_TRUE = "catalog:featured:true";
    public static final String KEY_FEATURED_FALSE = "catalog:featured:false";
    private static final Duration FEATURED_TTL = Duration.ofMinutes(10);

    private static final Logger log = LoggerFactory.getLogger(CatalogCacheService.class);

    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;

    public CatalogCacheService(StringRedisTemplate redisTemplate, JsonMapper jsonMapper) {
        this.redisTemplate = redisTemplate;
        this.jsonMapper = jsonMapper;
    }

    public Optional<FeaturedWorksResponse> getFeatured(boolean includeNsfw) {
        String key = resolveKey(includeNsfw);
        try {
            String payload = redisTemplate.opsForValue().get(key);
            if (payload == null || payload.isBlank()) {
                return Optional.empty();
            }
            return Optional.ofNullable(jsonMapper.readValue(payload, FeaturedWorksResponse.class));
        } catch (Exception ex) {
            log.warn("No se pudo leer la caché de destacados para la clave '{}'. Continuando sin caché.", key, ex);
            return Optional.empty();
        }
    }

    public void putFeatured(boolean includeNsfw, FeaturedWorksResponse value) {
        if (value == null) {
            return;
        }
        String key = resolveKey(includeNsfw);
        try {
            String payload = jsonMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, payload, FEATURED_TTL);
        } catch (Exception ex) {
            log.warn("No se pudo guardar la caché de destacados para la clave '{}'.", key, ex);
        }
    }

    public void evictFeaturedCache() {
        try {
            redisTemplate.delete(List.of(KEY_FEATURED_TRUE, KEY_FEATURED_FALSE));
        } catch (Exception ex) {
            log.warn("No se pudo invalidar la caché de obras destacadas en Redis.", ex);
        }
    }

    private String resolveKey(boolean includeNsfw) {
        return includeNsfw ? KEY_FEATURED_TRUE : KEY_FEATURED_FALSE;
    }
}
