package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import org.springframework.beans.factory.annotation.Qualifier;
import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统健康检查控制器
 * <p>
 * 提供系统健康状态检查接口，用于监控和负载均衡器健康探测
 * </p>
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/health")
public class ImHealthCheckController {

    private static final Logger log = LoggerFactory.getLogger(ImHealthCheckController.class);

    private static final String HEALTH_CHECK_TEST_KEY = "health:check:test";
    private static final String HEALTH_CHECK_KEY = "health:check";
    private static final String REDIS_PING_VALUE = "ping";
    private static final int HEALTH_CHECK_TTL_SECONDS = 5;
    private static final int DB_CONNECTION_TIMEOUT_SECONDS = 1;

    /** 健康状态：正常 */
    private static final String STATUS_UP = "UP";
    /** 健康状态：异常 */
    private static final String STATUS_DOWN = "DOWN";
    /** 就绪状态：就绪 */
    private static final String STATUS_READY = "READY";
    /** 就绪状态：未就绪 */
    private static final String STATUS_NOT_READY = "NOT_READY";
    /** 存活状态 */
    private static final String STATUS_ALIVE = "ALIVE";

    private final DataSource dataSource;
    private final @Qualifier("imRedisTemplate") RedisTemplate<String, Object> redisTemplate;

    public ImHealthCheckController(DataSource dataSource, @Qualifier("imRedisTemplate") RedisTemplate<String, Object> redisTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 基础健康检查
     * 用于负载均衡器探测，只返回200或503状态码
     */
    @GetMapping
    public Result<Void> health() {
        return Result.success("系统运行正常");
    }

    /**
     * 详细健康检查
     * 返回各组件的详细状态
     */
    
    @GetMapping("/detail")
    public Result<Map<String, Object>> healthDetail() {
        Map<String, Object> health = new HashMap<>();

        // 系统状态
        health.put("status", STATUS_UP);
        health.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // 数据库健康检查
        health.put("database", checkDatabaseHealth());

        // Redis健康检查
        health.put("redis", checkRedisHealth());

        // WebSocket连接数
        health.put("websocket", checkWebSocketHealth());

        // JVM内存信息
        health.put("jvm", getJvmInfo());

        return Result.success(health);
    }

    /**
     * 数据库健康检查
     */
    private Map<String, Object> checkDatabaseHealth() {
        Map<String, Object> db = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try (Connection conn = dataSource.getConnection()) {
            boolean isValid = conn.isValid(DB_CONNECTION_TIMEOUT_SECONDS);
            long responseTime = System.currentTimeMillis() - startTime;

            db.put("status", isValid ? STATUS_UP : STATUS_DOWN);
            db.put("responseTime", responseTime + "ms");

            if (!isValid) {
                db.put("error", "数据库连接无效");
            }
        } catch (Exception e) {
            db.put("status", "DOWN");
            db.put("error", e.getMessage());
            log.error("数据库健康检查失败", e);
        }

        return db;
    }

    /**
     * Redis健康检查
     */
    private Map<String, Object> checkRedisHealth() {
        Map<String, Object> redis = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            String testKey = HEALTH_CHECK_TEST_KEY;
            redisTemplate.opsForValue().set(testKey, REDIS_PING_VALUE, HEALTH_CHECK_TTL_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            String result = redisTemplate.opsForValue().get(testKey).toString();
            redisTemplate.delete(testKey);

            long responseTime = System.currentTimeMillis() - startTime;
            redis.put("status", REDIS_PING_VALUE.equals(result) ? STATUS_UP : STATUS_DOWN);
            redis.put("responseTime", responseTime + "ms");
        } catch (Exception e) {
            redis.put("status", STATUS_DOWN);
            redis.put("error", e.getMessage());
            log.error("Redis健康检查失败", e);
        }

        return redis;
    }

    /**
     * WebSocket健康检查
     */
    private Map<String, Object> checkWebSocketHealth() {
        Map<String, Object> ws = new HashMap<>();

        try {
            int onlineCount = ImWebSocketEndpoint.getOnlineUserCount();
            ws.put("status", STATUS_UP);
            ws.put("onlineUsers", onlineCount);
        } catch (Exception e) {
            ws.put("status", STATUS_DOWN);
            ws.put("error", e.getMessage());
            log.error("WebSocket健康检查失败", e);
        }

        return ws;
    }

    /**
     * JVM信息
     */
    private Map<String, Object> getJvmInfo() {
        Map<String, Object> jvm = new HashMap<>();

        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory();

        jvm.put("status", STATUS_UP);
        jvm.put("totalMemory", formatBytes(totalMemory));
        jvm.put("usedMemory", formatBytes(usedMemory));
        jvm.put("freeMemory", formatBytes(freeMemory));
        jvm.put("maxMemory", formatBytes(maxMemory));
        jvm.put("memoryUsage", String.format("%.2f%%", (usedMemory * 100.0 / maxMemory)));
        jvm.put("processors", runtime.availableProcessors());

        return jvm;
    }

    /**
     * 格式化字节大小
     */
    private String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        }
    }

    /**
     * 只读健康检查（不需要认证）
     */
    @GetMapping("/readiness")
    public Result<Map<String, Object>> readiness() {
        Map<String, Object> readiness = new HashMap<>();
        boolean ready = true;

        // 检查数据库
        try (Connection conn = dataSource.getConnection()) {
            readiness.put("database", conn.isValid(DB_CONNECTION_TIMEOUT_SECONDS) ? STATUS_UP : STATUS_DOWN);
            if (!conn.isValid(DB_CONNECTION_TIMEOUT_SECONDS)) {
                ready = false;
            }
        } catch (Exception e) {
            readiness.put("database", STATUS_DOWN);
            ready = false;
        }

        // 检查Redis
        try {
            redisTemplate.opsForValue().get(HEALTH_CHECK_KEY);
            readiness.put("redis", STATUS_UP);
        } catch (Exception e) {
            readiness.put("redis", STATUS_DOWN);
            ready = false;
        }

        readiness.put("status", ready ? STATUS_READY : STATUS_NOT_READY);
        return ready ? Result.success(readiness) : Result.error(503, "系统未就绪", readiness);
    }

    /**
     * 存活检查（Kubernetes探针使用）
     */
    @GetMapping("/liveness")
    public Result<Map<String, Object>> liveness() {
        Map<String, Object> liveness = new HashMap<>();
        liveness.put("status", STATUS_ALIVE);
        liveness.put("timestamp", System.currentTimeMillis());
        return Result.success(liveness);
    }
}

