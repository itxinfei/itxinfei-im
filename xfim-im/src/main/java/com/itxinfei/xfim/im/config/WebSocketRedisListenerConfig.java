package com.itxinfei.xfim.im.config;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import tools.jackson.databind.ObjectMapper;
import com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * WebSocket分布式消息路由配置
 * 通过Redis Pub/Sub实现跨节点WebSocket消息推送
 */
@Configuration
public class WebSocketRedisListenerConfig {

    private static final Logger log = LoggerFactory.getLogger(WebSocketRedisListenerConfig.class);
    private static final String IM_WS_CHANNEL = "im:ws:broadcast";

    private static final String JSON_KEY_BROADCAST_ALL = "broadcastAll";
    private static final String JSON_KEY_MESSAGE_JSON = "messageJson";
    private static final String JSON_KEY_TARGET_USER_ID = "targetUserId";
    private static final String JSON_KEY_NODE_ID = "nodeId";
    private static final ObjectMapper JACKSON_MAPPER = new ObjectMapper();

    // 当前节点标识，用于过滤自身发出的 Redis 广播（static 供内部类访问）
    private static String localNodeId;

    @Autowired
    private RedisMessageListenerContainer redisContainer;

    @PostConstruct
    public void init() {
        // 生成本节点唯一标识
        try {
            String host = java.net.InetAddress.getLocalHost().getHostAddress();
            localNodeId = host + "_" + System.currentTimeMillis();
        } catch (Exception e) {
            localNodeId = "node_" + System.currentTimeMillis();
        }
        // 添加消息监听器，监听WebSocket广播频道
        redisContainer.addMessageListener(new WebSocketMessageListener(), new ChannelTopic(IM_WS_CHANNEL));
        log.info("WebSocket Redis Pub/Sub 监听器已启动，监听频道: {}, nodeId: {}", IM_WS_CHANNEL, localNodeId);
    }

    /**
     * 获取当前节点标识（供广播服务发布消息时标记来源节点）
     *
     * @return 节点标识
     */
    public static String getLocalNodeId() {
        return localNodeId;
    }

    /**
     * 解析广播消息体，兼容三种包装形式
     * 1. 纯 JSON 对象：{"broadcastAll":true,...}
     * 2. 类型化数组：["java.util.HashMap",{...}]
     * 3. JSON 字符串："{\"broadcastAll\":true,...}"
     *
     * @param root 原始解析节点
     * @return 业务对象节点，无法识别返回 null
     */
    private static tools.jackson.databind.JsonNode unwrapBroadcastNode(tools.jackson.databind.JsonNode root) {
        if (root == null) {
            return null;
        }
        if (root.isObject()) {
            return root;
        }
        if (root.isArray() && root.size() >= 2 && root.get(1).isObject()) {
            return root.get(1);
        }
        if (root.isTextual()) {
            try {
                tools.jackson.databind.JsonNode nested = JACKSON_MAPPER.readTree(root.asText());
                return nested != null && nested.isObject() ? nested : null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    /**
     * Redis消息监听器
     * 接收跨节点消息并路由到本地WebSocket会话
     */
    private static class WebSocketMessageListener implements MessageListener {

        private static final Logger listenerLog = LoggerFactory.getLogger(WebSocketMessageListener.class);

        @Override
        @SuppressWarnings("unchecked")
        public void onMessage(Message message, byte[] pattern) {
            try {
                String body = new String(message.getBody());
                listenerLog.debug("收到Redis广播消息: {}", body);

                // 消息格式：
                // 1. 全量广播: {"broadcastAll": true, "messageJson": "..."}
                // 2. 单用户发送: {"targetUserId": Long, "messageJson": "..."}
                // 兼容 Redis 序列化器产生的包装：JSON 对象 / 类型化数组 / JSON 字符串
                tools.jackson.databind.JsonNode root = JACKSON_MAPPER.readTree(body);
                tools.jackson.databind.JsonNode obj = unwrapBroadcastNode(root);
                if (obj == null || !obj.isObject()) {
                    listenerLog.warn("非JSON对象格式消息，跳过处理: {}", body);
                    return;
                }

                if (obj.has(JSON_KEY_BROADCAST_ALL)) {
                    // 全量广播消息 — 跳过本节点发出的消息，避免重复推送
                    String remoteNodeId = obj.has(JSON_KEY_NODE_ID) ? obj.get(JSON_KEY_NODE_ID).asText() : null;
                    if (localNodeId.equals(remoteNodeId)) {
                        listenerLog.debug("跳过本节点全量广播消息");
                        return;
                    }
                    String messageJson = obj.has(JSON_KEY_MESSAGE_JSON) ? obj.get(JSON_KEY_MESSAGE_JSON).asText() : null;
                    if (obj.get(JSON_KEY_BROADCAST_ALL).asBoolean()) {
                        // 广播给所有在线用户
                        ImWebSocketEndpoint.broadcastToAllOnline(messageJson);
                        listenerLog.debug("全量广播消息已分发到本地用户");
                    }
                } else if (obj.has(JSON_KEY_TARGET_USER_ID)) {
                    // 单用户消息 — 跳过本节点发出的消息，避免重复推送
                    String remoteNodeId = obj.has(JSON_KEY_NODE_ID) ? obj.get(JSON_KEY_NODE_ID).asText() : null;
                    if (localNodeId.equals(remoteNodeId)) {
                        listenerLog.debug("跳过本节点广播消息: targetUserId={}", obj.get(JSON_KEY_TARGET_USER_ID).asLong());
                        return;
                    }

                    Long targetUserId = obj.get(JSON_KEY_TARGET_USER_ID).asLong();
                    String messageJson = obj.has(JSON_KEY_MESSAGE_JSON) ? obj.get(JSON_KEY_MESSAGE_JSON).asText() : null;

                    if (targetUserId != null) {
                        ImWebSocketEndpoint.sendToUser(targetUserId, messageJson);
                        listenerLog.debug("单用户消息已路由: userId={}", targetUserId);
                    }
                }
            } catch (Exception e) {
                listenerLog.error("处理Redis广播消息异常", e);
            }
        }
    }
}
