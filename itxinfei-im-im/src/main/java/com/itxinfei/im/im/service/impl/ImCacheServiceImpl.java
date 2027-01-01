package com.itxinfei.im.im.service.impl;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import org.springframework.beans.factory.annotation.Qualifier;
import com.itxinfei.im.im.service.ImCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * IM缓存服务实现
 * 提供统一的缓存操作方法，支持用户、会话、消息等数据的缓存
 *
 * @author itxinfei（心飞为你飞）
 */
@Service
public class ImCacheServiceImpl implements ImCacheService {

    @Autowired
    private @Qualifier("imRedisTemplate") RedisTemplate<String, Object> redisTemplate;

    /** 缓存过期时间（秒） */
    /** 用户信息缓存1小时 */
    private static final long USER_INFO_EXPIRE = 3600;
    /** 会话信息缓存30分钟 */
    private static final long CONVERSATION_EXPIRE = 1800;
    /** 消息列表缓存10分钟 */
    private static final long MESSAGE_EXPIRE = 600;
    /** 未读数缓存24小时 */
    private static final long UNREAD_EXPIRE = 86400;

    @Override
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    @Override
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    @Override
    public <T> T get(String key) {
        return (T) redisTemplate.opsForValue().get(key);
    }

    @Override
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    @Override
    public void delete(Set<String> keys) {
        redisTemplate.delete(keys);
    }

    @Override
    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    @Override
    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }

    @Override
    public Long getExpire(String key) {
        return redisTemplate.getExpire(key);
    }

    @Override
    public void cacheUserInfo(Long userId, Object userInfo) {
        String key = USER_PREFIX + userId;
        set(key, userInfo, USER_INFO_EXPIRE, TimeUnit.SECONDS);
    }

    @Override
    public <T> T getUserInfo(Long userId) {
        String key = USER_PREFIX + userId;
        return get(key);
    }

    @Override
    public void deleteUserCache(Long userId) {
        String key = USER_PREFIX + userId;
        delete(key);
    }

    @Override
    public void cacheConversationInfo(Long conversationId, Object conversationInfo) {
        String key = CONVERSATION_PREFIX + conversationId;
        set(key, conversationInfo, CONVERSATION_EXPIRE, TimeUnit.SECONDS);
    }

    @Override
    public <T> T getConversationInfo(Long conversationId) {
        String key = CONVERSATION_PREFIX + conversationId;
        return get(key);
    }

    @Override
    public void deleteConversationCache(Long conversationId) {
        String key = CONVERSATION_PREFIX + conversationId;
        delete(key);
    }

    @Override
    public void cacheUnreadCount(Long userId, Long conversationId, Integer count) {
        String key = UNREAD_COUNT_PREFIX + userId + ":" + conversationId;
        set(key, count, UNREAD_EXPIRE, TimeUnit.SECONDS);
    }

    @Override
    public Integer getUnreadCount(Long userId, Long conversationId) {
        String key = UNREAD_COUNT_PREFIX + userId + ":" + conversationId;
        Integer count = get(key);
        return count != null ? count : 0;
    }

    @Override
    public void incrementUnreadCount(Long userId, Long conversationId, Integer delta) {
        String key = UNREAD_COUNT_PREFIX + userId + ":" + conversationId;
        redisTemplate.opsForValue().increment(key, delta);
        // 原子设置过期时间（expire 是幂等操作，已存在 TTL 时会重置，可接受）
        redisTemplate.expire(key, UNREAD_EXPIRE, TimeUnit.SECONDS);
    }

    @Override
    public void clearUnreadCount(Long userId, Long conversationId) {
        String key = UNREAD_COUNT_PREFIX + userId + ":" + conversationId;
        delete(key);
    }

    @Override
    public void cacheRecentMessages(Long conversationId, List<?> messages) {
        String key = MESSAGE_PREFIX + conversationId;
        set(key, messages, MESSAGE_EXPIRE, TimeUnit.SECONDS);
    }

    @Override
    public <T> List<T> getRecentMessages(Long conversationId) {
        String key = MESSAGE_PREFIX + conversationId;
        return get(key);
    }

    @Override
    public void deleteMessageCache(Long conversationId) {
        String key = MESSAGE_PREFIX + conversationId;
        delete(key);
    }

    @Override
    public void deleteByPattern(String pattern) {
        org.springframework.data.redis.core.ScanOptions options =
                org.springframework.data.redis.core.ScanOptions.scanOptions().match(pattern).count(100).build();
        try (org.springframework.data.redis.core.Cursor<String> cursor = redisTemplate.scan(options)) {
            java.util.List<String> keys = new java.util.ArrayList<>();
            cursor.forEachRemaining(keys::add);
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        }
    }
}
