package com.itxinfei.xfim.im.config;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.DefaultTyping;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

import java.time.Duration;

/**
 * 缓存配置
 * 优先使用Redis，Redis不可用时回退到本地缓存
 *
 * @author itxinfei
 */
@Configuration
@EnableCaching
public class CacheConfig {

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        try {
            // 必须启用默认类型信息，否则缓存值反序列化会得到 LinkedHashMap，
            // 在 @Cacheable 返回时触发 ClassCastException
            JsonMapper mapper = JsonMapper.builder()
                    .activateDefaultTyping(BasicPolymorphicTypeValidator.builder()
                            .allowIfBaseType(Object.class)
                            .allowIfSubType("com.itxinfei.xfim.im.")
                            .allowIfSubType("com.itxinfei.xfim.common.")
                            .allowIfSubType("java.util.")
                            .allowIfSubType("java.time.")
                            .allowIfSubType("java.lang.")
                            .build(), DefaultTyping.NON_FINAL)
                    .build();

            RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                    .entryTtl(Duration.ofHours(1))
                    .serializeKeysWith(RedisSerializationContext.SerializationPair
                            .fromSerializer(new StringRedisSerializer()))
                    .serializeValuesWith(RedisSerializationContext.SerializationPair
                            .fromSerializer(new GenericJacksonJsonRedisSerializer(mapper)))
                    .disableCachingNullValues();

            log.info("使用Redis缓存管理器（Jackson 3 + ISO-8601）");
            return RedisCacheManager.builder(connectionFactory)
                    .cacheDefaults(config)
                    .transactionAware()
                    .build();
        } catch (Exception e) {
            log.warn("Redis不可用，回退到本地缓存: {}", e.getMessage());
            return new ConcurrentMapCacheManager(
                    "user_local_cache", "conversation_cache", "session_cache"
            );
        }
    }
}
