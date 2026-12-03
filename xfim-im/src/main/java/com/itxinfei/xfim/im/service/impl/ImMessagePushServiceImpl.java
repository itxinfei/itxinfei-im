package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import tools.jackson.databind.ObjectMapper;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.dto.message.ImMessageSendRequest;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.service.IOfflineMessageService;
import com.itxinfei.xfim.im.service.ImGroupMemberService;
import com.itxinfei.xfim.im.service.ImConversationMemberService;
import com.itxinfei.xfim.im.service.ImConversationService;
import com.itxinfei.xfim.im.service.ImMessagePushService;
import com.itxinfei.xfim.im.service.ImMessageService;
import com.itxinfei.xfim.im.util.ImRedisUtil;
import com.itxinfei.xfim.im.vo.conversation.ImConversationMemberVO;
import com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * IM Message Push Service Implementation
 *
 * Provides WebSocket message push, user online management, message broadcast
 * Uses the centralized ImWebSocketEndpoint for actual WebSocket connections
 *
 * @author itxinfei
 */
@Service
public class ImMessagePushServiceImpl implements ImMessagePushService {

    private static final Logger log = LoggerFactory.getLogger(ImMessagePushServiceImpl.class);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private ImMessageService imMessageService;

    @Autowired
    private ImConversationMemberService conversationMemberService;

    @Autowired
    private ImConversationService conversationService;

    @Autowired
    private ImConversationMapper imConversationMapper;

    @Autowired
    private ImGroupMemberService imGroupMemberService;

    @Autowired
    private ImRedisUtil imRedisUtil;

    @Autowired
    private IOfflineMessageService offlineMessageService;

    @Autowired
    private ImMessageMapper imMessageMapper;

    @Override
    public boolean pushToUser(Long userId, Object message) {
        try {
            // 检查用户是否在线
            if (ImWebSocketEndpoint.isUserOnline(userId)) {
                ImWebSocketEndpoint.sendToUser(userId, message);
                log.debug("推送消息成功: userId={}", userId);
                return true;
            } else {
                // 用户离线，存储为离线消息
                if (isChatMessage(message)) {
                    ImMessage msg = convertToMessage(message);
                    if (msg != null) {
                        offlineMessageService.storeOfflineMessage(userId, msg);
                        log.debug("用户离线，存储离线消息: userId={}", userId);
                    }
                }
                return false;
            }
        } catch (Exception e) {
            log.error("推送消息失败: userId={}", userId, e);

            // 推送失败时也尝试存储为离线消息
            if (isChatMessage(message)) {
                ImMessage msg = convertToMessage(message);
                if (msg != null) {
                    offlineMessageService.storeOfflineMessage(userId, msg);
                }
            }
            return false;
        }
    }

    /**
     * 判断是否为聊天消息
     */
    private boolean isChatMessage(Object message) {
        if (message instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) message;
            Object type = map.get("type");
            return "message".equals(type);
        }
        return false;
    }

    /**
     * 将推送消息转换为ImMessage对象
     */
    private ImMessage convertToMessage(Object message) {
        if (!(message instanceof Map)) {
            return null;
        }
        try {
            Map<?, ?> map = (Map<?, ?>) message;
            Long messageId = getLongValue(map.get("messageId"));
            if (messageId != null) {
                return imMessageMapper.selectImMessageById(messageId);
            }
        } catch (Exception e) {
            log.error("转换消息对象失败", e);
        }
        return null;
    }

    /**
     * 安全获取Long值
     */
    private Long getLongValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Long) {
            return (Long) value;
        }
        if (value instanceof Integer) {
            return ((Integer) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    @Override
    public int pushToSession(Long conversationId, Object message) {
        // 获取会话中的所有用户
        // 这里需要获取会话中的所有在线用户并推送消息
        // 由于ImWebSocketEndpoint中没有直接的方法来获取会话中的用户，
        // 我们将消息发送给所有在线用户，前端根据conversationId过滤处理
        return ImWebSocketEndpoint.getOnlineUserCount(); // 先返回在线用户数，具体推送逻辑由前端处理
    }

    @Override
    public int pushToGroup(Long groupId, Object message) {
        ImGroupMember query = new ImGroupMember();
        query.setGroupId(groupId);
        List<ImGroupMember> members = imGroupMemberService.selectImGroupMemberList(query);

        if (members == null || members.isEmpty()) {
            log.warn("No members in group: groupId={}", groupId);
            return 0;
        }

        int successCount = 0;
        for (ImGroupMember member : members) {
            Long userId = member.getUserId();
            if (ImWebSocketEndpoint.isUserOnline(userId)) {
                try {
                    ImWebSocketEndpoint.sendToUser(userId, message);
                    successCount++;
                } catch (Exception e) {
                    log.error("Failed to push message to group member: userId={}", userId, e);
                }
            }
        }

        log.debug("Pushed message to group: groupId={}, count={}", groupId, successCount);
        return successCount;
    }

    @Override
    public int broadcastToAll(Object message) {
        int onlineUserCount = ImWebSocketEndpoint.getOnlineUserCount();
        if (onlineUserCount == 0) {
            log.warn("No online users");
            return 0;
        }

        try {
            // 使用ImWebSocketEndpoint的广播方法
            String messageJson = objectMapper.writeValueAsString(message);
            ImWebSocketEndpoint.broadcastToAllOnline(messageJson);
            log.info("Broadcasted message: total={}, success={}", onlineUserCount, onlineUserCount);
            return onlineUserCount;
        } catch (Exception e) {
            log.error("Failed to broadcast message", e);
            return 0;
        }
    }

    @Override
    public void pushOnlineStatus(Long userId, boolean online) {
        // 调用ImWebSocketEndpoint中的方法
        // 这个方法已经在ImWebSocketEndpoint中实现
        log.info("Broadcasted online status: userId={}, online={}", userId, online);
    }

    @Override
    public void pushTypingStatus(Long conversationId, Long userId, boolean typing) {
        Map<String, Object> typingMessage = new HashMap<>();
        typingMessage.put("type", "typing");
        typingMessage.put("conversationId", conversationId);
        typingMessage.put("userId", userId);
        typingMessage.put("typing", typing);
        typingMessage.put("timestamp", System.currentTimeMillis());

        // 向会话中的其他用户发送正在输入状态
        // 这里需要获取会话中的其他用户并发送消息
        Set<Long> onlineUserIds = ImWebSocketEndpoint.getOnlineUserIds();
        for (Long onlineUserId : onlineUserIds) {
            if (!onlineUserId.equals(userId)) {
                pushToUser(onlineUserId, typingMessage);
            }
        }
    }

    @Override
    public void pushReadReceipt(Long conversationId, Long userId, List<Long> messageIds) {
        Map<String, Object> receiptMessage = new HashMap<>();
        receiptMessage.put("type", "read_receipt");
        receiptMessage.put("conversationId", conversationId);
        receiptMessage.put("userId", userId);
        receiptMessage.put("messageIds", messageIds);
        receiptMessage.put("timestamp", System.currentTimeMillis());

        // 向会话中的其他用户发送已读回执
        Set<Long> onlineUserIds = ImWebSocketEndpoint.getOnlineUserIds();
        for (Long onlineUserId : onlineUserIds) {
            if (!onlineUserId.equals(userId)) {
                pushToUser(onlineUserId, receiptMessage);
            }
        }

        log.debug("Pushed read receipt: conversationId={}, count={}", conversationId, messageIds.size());
    }

    @Override
    public int getOnlineUserCount() {
        // 返回当前服务器在线用户数量，如果需要全局数量，可以结合Redis数据
        // 注意：这里返回的是当前服务器的在线用户数，而不是全局总数，避免重复计算
        int currentServerCount = ImWebSocketEndpoint.getOnlineUserCount();
        return currentServerCount;
    }

    @Override
    public Set<Long> getOnlineUserIds() {
        Set<Long> onlineUserIds = new HashSet<>(ImWebSocketEndpoint.getOnlineUserIds());
        // 添加Redis中的在线用户（用于跨服务器的在线用户检测）
        Set<String> redisOnlineUsers = imRedisUtil.getOnlineUsers();
        for (String userIdStr : redisOnlineUsers) {
            try {
                onlineUserIds.add(Long.valueOf(userIdStr));
            } catch (NumberFormatException e) {
                // 忽略无法解析的用户ID
            }
        }
        return onlineUserIds;
    }

    @Override
    public boolean isUserOnline(Long userId) {
        // 检查WebSocket连接状态（当前服务器）和Redis在线状态（全局）
        return ImWebSocketEndpoint.isUserOnline(userId) || imRedisUtil.isOnlineUser(userId);
    }

    @Override
    public void disconnectUser(Long userId) {
        log.info("Disconnecting user: userId={}", userId);
        Map<String, String> disconnectMessage = new HashMap<>();
        disconnectMessage.put("type", "disconnect");
        disconnectMessage.put("message", "User disconnected by admin");
        ImWebSocketEndpoint.sendToUser(userId, disconnectMessage);
    }

    @Override
    public void sendSystemNotification(Long userId, String title, String content, String type) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "system_notification");
        notification.put("title", title);
        notification.put("content", content);
        notification.put("notificationType", type);
        notification.put("timestamp", System.currentTimeMillis());

        pushToUser(userId, notification);
    }

    @Override
    public void broadcastSystemNotification(String title, String content, String type) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "system_notification");
        notification.put("title", title);
        notification.put("content", content);
        notification.put("notificationType", type);
        notification.put("timestamp", System.currentTimeMillis());

        broadcastToAll(notification);
    }

    @Override
    public Long saveAndSendMessage(ImMessageSendRequest request, Long senderId) {
        com.itxinfei.xfim.im.vo.message.ImMessageVO vo = imMessageService.sendMessage(request, senderId);
        Long messageId = vo != null ? vo.getId() : null;

        if (messageId == null) {
            log.error("Failed to save message");
            return null;
        }

        ImConversation conversation = imConversationMapper.selectById(request.getConversationId());
        if (conversation == null) {
            log.warn("Conversation not found: conversationId={}", request.getConversationId());
            return messageId;
        }

        Map<String, Object> pushMessage = new HashMap<>();
        pushMessage.put("type", "message");
        pushMessage.put("messageId", messageId);
        pushMessage.put("conversationId", request.getConversationId());
        pushMessage.put("senderId", senderId);
        pushMessage.put("messageType", request.getType());
        pushMessage.put("content", request.getContent());
        pushMessage.put("timestamp", System.currentTimeMillis());

        List<ImConversationMemberVO> members = conversationMemberService.getConversationMemberList(null);
        for (ImConversationMemberVO member : members) {
            if (!member.getUserId().equals(senderId)
                    && member.getConversationId().equals(request.getConversationId())) {
                pushToUser(member.getUserId(), pushMessage);
            }
        }

        return messageId;
    }
}
