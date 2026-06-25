package com.company.ecommerce.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  REDIS CONFIGURATION — Caching Setup                              ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * Configures:
 *   - JSON serialization (readable Redis keys/values)
 *   - Per-cache TTL settings
 *   - Null value handling
 *
 * MERN equivalent: your Redis client setup
 *
 *   const redis = new Redis({
 *     host: process.env.REDIS_HOST,
 *     port: process.env.REDIS_PORT
 *   });
 *
 *   // With JSON auto-serialize:
 *   const cache = async (key, ttl, fetchFn) => {
 *     const cached = await redis.get(key);
 *     if (cached) return JSON.parse(cached);
 *     const data = await fetchFn();
 *     await redis.setex(key, ttl, JSON.stringify(data));
 *     return data;
 *   };
 *
 * Spring does all the caching logic automatically via @Cacheable.
 * We just configure HOW to serialize and how long to keep things.
 */
@Configuration
public class RedisConfig implements CachingConfigurer {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        // Keys: plain strings  ("users::user-123-uuid")
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());

        // Values: JSON  ({ "id": "...", "username": "..." })
        GenericJackson2JsonRedisSerializer jsonSerializer = jsonSerializer();
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        template.afterPropertiesSet();
        return template;
        /*
         * Without custom serializer: Redis stores binary JVM-serialized objects.
         *   PRO: slightly faster
         *   CON: unreadable in redis-cli, version-sensitive (class changes break it)
         *
         * With JSON serializer: Redis stores human-readable JSON.
         *   PRO: debuggable, cross-language, resilient to minor class changes
         *   CON: slightly more storage, slightly slower
         *
         * USE JSON in production. The benefits far outweigh the cost.
         */
    }

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration
            .defaultCacheConfig()
            .entryTtl(Duration.ofHours(1))              // default: 1 hour TTL
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(jsonSerializer()))
            .disableCachingNullValues();
        /*
         * disableCachingNullValues():
         * If service returns null (user not found) → don't cache null.
         * If cached: future requests return null (looks like a cache hit = bug).
         *
         * Instead, throw UserNotFoundException → no caching → correct 404 every time.
         */

        // ── Per-cache TTL Configuration ───────────────────────────────
        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        cacheConfigs.put("users",    defaultConfig.entryTtl(Duration.ofMinutes(30)));
        cacheConfigs.put("products", defaultConfig.entryTtl(Duration.ofHours(2)));
        cacheConfigs.put("orders",   defaultConfig.entryTtl(Duration.ofMinutes(15)));
        /*
         * Different data has different "freshness" requirements:
         *   users:    30 min — profile data changes occasionally
         *   products: 2 hours — product info changes rarely
         *   orders:   15 min — order status changes frequently
         *
         * Node.js: redis.setex(`user:${id}`, 1800, JSON.stringify(user));
         *          redis.setex(`product:${id}`, 7200, JSON.stringify(product));
         * Spring: configured once here, applied everywhere via @Cacheable.
         */

        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigs)
            .build();
    }

    private GenericJackson2JsonRedisSerializer jsonSerializer() {
        ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            // JavaTimeModule: handles LocalDateTime, Instant, ZonedDateTime serialization
            // Without this: Jackson can't serialize Java 8+ date/time types
            .activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY
            );
        // activateDefaultTyping: stores class type info in JSON so deserialization works
        // "@class": "com.company.ecommerce.domain.user.dto.response.UserResponse"
        return new GenericJackson2JsonRedisSerializer(objectMapper);
    }
}
