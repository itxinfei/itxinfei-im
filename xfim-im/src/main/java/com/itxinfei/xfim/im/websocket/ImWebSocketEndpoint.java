package com.itxinfei.xfim.im.websocket;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImMessageService;
import com.itxinfei.xfim.im.service.IOfflineMessageService;
import com.itxinfei.xfim.im.service.ImWebSocketBroadcastService;
import com.itxinfei.xfim.im.util.ImRedisUtil;
import com.itxinfei.xfim.framework.web.service.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.websocket.*;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpoint;
import jakarta.websocket.server.ServerEndpointConfig;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 实时通信端点
 *
 * 处理客户端的 WebSocket 连接、消息发送、在线状态管理等
 * 支持单聊、群聊、消息推送等功能
 *
 * @author itxinfei
 */
@Component
@ServerEndpoint(value = "/ws/im", configurator = ImWebSocketEndpoint.WebSocketConfigurator.class)
public class ImWebSocketEndpoint {

    private static final Logger log = LoggerFactory.getLogger(ImWebSocketEndpoint.class);

    /**
     * ObjectMapper 单例（线程安全）
     */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 存储所有在线用户的 WebSocket 会话（用户ID -> 会话）
     */
    private static final Map<Long, Session> onlineUsers = new ConcurrentHashMap<>();

    /**
     * 存储会话到用户ID的映射（会话 -> 用户ID）
     */
    private static final Map<Session, Long> sessionUserMap = new ConcurrentHashMap<>();

    /**
     * Spring ApplicationContext（用于获取Bean）
     */
    private static ApplicationContext applicationContext;

    private static ImMessageService staticImMessageService;
    private static TokenService staticTokenService;
    private static ImSysUserMapper staticImUserMapper;
    private static ImRedisUtil staticImRedisUtil;
    private static ImWebSocketBroadcastService staticBroadcastService;
    private static IOfflineMessageService staticOfflineMessageService;
    private static boolean staticSecurityEnabled;

    @Autowired
    public void setImMessageService(ImMessageService imMessageService) {
        staticImMessageService = imMessageService;
    }

    @Autowired
    public void setTokenService(TokenService tokenService) {
        staticTokenService = tokenService;
    }

    @Autowired
    public void setBroadcastService(ImWebSocketBroadcastService broadcastService) {
        staticBroadcastService = broadcastService;
    }

    @Autowired
    @org.springframework.context.annotation.Lazy
    public void setOfflineMessageService(IOfflineMessageService offlineMessageService) {
        staticOfflineMessageService = offlineMessageService;
    }

    @Autowired
    public void setImUserMapper(ImSysUserMapper imUserMapper) {
        staticImUserMapper = imUserMapper;
    }

    /**
     * 从若依 token 解析用户ID
     *
     * @param token 令牌
     * @return 用户ID，解析失败返回 null
     */
    private static Long resolveUserId(String token) {
        if (token == null || token.isEmpty() || staticTokenService == null) {
            return null;
        }
        try {
            String username = staticTokenService.getUsernameFromToken(token);
            if (username == null) {
                return null;
            }
            SysUser user = staticImUserMapper.selectImUserByUsername(username);
            return user != null ? user.getUserId() : null;
        } catch (Exception e) {
            log.warn("从token解析用户ID失败", e);
            return null;
        }
    }

    @Autowired
    public void setImRedisUtil(ImRedisUtil imRedisUtil) {
        staticImRedisUtil = imRedisUtil;
    }

    /**
     * 注入ApplicationContext（用于获取其他Bean）
     */
    @Autowired
    public void setApplicationContext(ApplicationContext context) {
        applicationContext = context;
    }

    /**
     * 获取在线用户集合（供 ImMessageController 使用）
     */
    public static Map<Long, Session> getOnlineUsers() {
        return onlineUsers;
    }

    @Value("${app.security.enabled:true}")
    public void setSecurityEnabled(boolean securityEnabled) {
        staticSecurityEnabled = securityEnabled;
    }

    /**
     * WebSocket 握手允许的 Origin 白名单。
     *
     * 浏览器发起的 WebSocket 不能自定义请求头，Origin 由浏览器填写，这里是挡「别的网页拿用户 cookie 连我们 ws」的最后一道。
     * 默认覆盖本地开发常用端口（Vite 5173 / H5 预览 5175 / 桌面备用 5211、5212 / 旧版 3000 / 后端 8080、8090），线上用 im.websocket.allowed-origins 覆盖，
     * 形如 `https://im.example.com`，多个用逗号分隔，写 `*` 表示不校验（仅限隔离的内网环境）。
     */
    private static Set<String> staticAllowedOrigins = new HashSet<>(Arrays.asList(
            "http://localhost:5173", "http://127.0.0.1:5173",
            "http://localhost:5175", "http://127.0.0.1:5175",
            "http://localhost:5211", "http://127.0.0.1:5211",
            "http://localhost:5212", "http://127.0.0.1:5212",
            "http://localhost:3000", "http://127.0.0.1:3000",
            "http://localhost:8080", "http://127.0.0.1:8080",
            "http://localhost:8090", "http://127.0.0.1:8090"));

    @Value("${im.websocket.allowed-origins:}")
    public void setAllowedOrigins(String origins) {
        if (origins == null || origins.isBlank()) {
            return;
        }
        Set<String> parsed = new HashSet<>();
        for (String item : origins.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                parsed.add(trimmed);
            }
        }
        if (!parsed.isEmpty()) {
            staticAllowedOrigins = parsed;
        }
    }

    /**
     * 客户端连接时调用
     * 验证 token 并建立 WebSocket 连接
     *
     * @param session WebSocket 会话
     */
    @OnOpen
    public void onOpen(Session session) {
        try {
            log.info("WebSocket 连接请求: sessionId={}", session.getId());

            // 从 Configurator 设置的用户属性中获取 token
            String tokenValue = (String) session.getUserProperties().get("token");
            
            Long userId = null;

            // 从token中解析用户ID
            if (tokenValue != null && !tokenValue.isEmpty() && staticTokenService != null) {
                try {
                    if (staticSecurityEnabled) {
                        log.debug("生产环境模式：进行token验证");
                        if (resolveUserId(tokenValue) == null) {
                            log.warn("WebSocket 连接失败: token 无效");
                            session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT, "token 无效或已过期"));
                            return;
                        }
                    } else {
                        log.debug("开发环境模式：跳过token验证，但仍然解析token中的用户ID");
                    }

                    userId = resolveUserId(tokenValue);
                    if (userId != null) {
                        log.info("从token解析到用户ID: userId={}", userId);
                    }
                } catch (Exception e) {
                    log.warn("从token解析用户ID失败", e);
                }
            }

            // 如果无法获取userId，连接暂时挂起，等待客户端发送认证消息
            if (userId == null) {
                log.warn("WebSocket连接时无法获取用户ID，等待客户端发送认证消息: sessionId={}", session.getId());
                sessionUserMap.put(session, -1L);
                sendMessage(session, buildStatusMessage("auth_required", null, "请发送认证消息"));
                return;
            }

            // 使用同步块确保连接更新的原子性，防止竞态条件
            synchronized (onlineUsers) {
                // 检查用户是否已存在在线连接，如果存在则关闭旧连接
                Session oldSession = onlineUsers.get(userId);
                if (oldSession != null && oldSession.isOpen()) {
                    log.info("用户已存在连接，关闭旧连接: userId={}, oldSessionId={}, newSessionId={}",
                            userId, oldSession.getId(), session.getId());
                    try {
                        // 先从映射中移除，防止并发问题
                        sessionUserMap.remove(oldSession);
                        oldSession.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "新连接建立"));
                    } catch (IOException e) {
                        log.error("关闭旧连接异常: userId={}", userId, e);
                    }
                }

                // 保存用户会话
                onlineUsers.put(userId, session);
                sessionUserMap.put(session, userId);
            }

            // 同步更新Redis中的在线状态
            if (staticImRedisUtil != null) {
                staticImRedisUtil.addOnlineUser(userId);
            }

            log.info("用户上线: userId={}, sessionId={}", userId, session.getId());

            // 广播用户上线消息
            if (staticBroadcastService != null) {
                staticBroadcastService.broadcastOnlineStatus(userId, true);
            }

            // 发送连接成功消息给客户端
            sendMessage(session, buildStatusMessage("connected", userId, true));

            // 推送离线消息（异步执行，避免阻塞连接建立）
            pushOfflineMessages(userId);

        } catch (Exception e) {
            log.error("WebSocket 连接处理异常", e);
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "服务器内部错误"));
            } catch (IOException ex) {
                log.error("关闭 WebSocket 会话异常", ex);
            }
        }
    }

    /**
     * 接收客户端消息
     * 根据消息类型分发到不同的处理方法
     *
     * @param message 消息内容
     * @param session WebSocket 会话
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        try {
            Long userId = sessionUserMap.get(session);
            if (userId == null) {
                log.warn("收到消息但用户未认证: sessionId={}", session.getId());
                sendMessage(session, buildStatusMessage("error", null, "请先认证"));
                return;
            }

            // 检查是否为未认证状态（-1表示未认证）
            if (userId == -1L) {
                // 只允许认证消息通过
                Map<String, Object> messageMap = MAPPER.readValue(message, new TypeReference<Map<String, Object>>() {
                });
                String type = (String) messageMap.get("type");
                if ("auth".equals(type)) {
                    // 传入 data 字段的内容，而不是整个 messageMap
                    Object payload = messageMap.get("data");
                    if (payload instanceof Map) {
                        //noinspection unchecked
                        Map<String, Object> authData = (Map<String, Object>) payload;
                        handleAuthMessage(session, authData);
                    } else {
                        sendMessage(session, buildStatusMessage("error", null, "认证消息格式错误"));
                    }
                } else {
                    sendMessage(session, buildStatusMessage("error", null, "请先认证"));
                }
                return;
            }

            log.debug("收到消息: userId={}, message={}", userId, message);

            ObjectMapper mapper = MAPPER;
            Map<String, Object> messageMap = mapper.readValue(message, new TypeReference<Map<String, Object>>() {
            });

            String type = (String) messageMap.get("type");
            Object payload = messageMap.get("data");

            switch (type) {
                case "auth":
                    // 处理认证消息（允许重新认证）
                    // 注意：payload 是 data 字段的内容，包含 token、userId 等认证信息
                    if (payload instanceof Map) {
                        //noinspection unchecked
                        Map<String, Object> authData = (Map<String, Object>) payload;
                        handleAuthMessage(session, authData);
                    } else {
                        sendMessage(session, buildStatusMessage("error", null, "认证消息格式错误"));
                    }
                    break;
                case "message":
                    // 处理聊天消息
                    handleChatMessage(userId, payload);
                    break;
                case "typing":
                    // 处理正在输入状态
                    handleTypingStatus(userId, payload);
                    break;
                case "read":
                    // 处理消息已读
                    handleReadReceipt(userId, payload);
                    break;
                case "delivered":
                    // 处理消息送达确认 (对方收到消息后发送的 ACK)
                    handleDeliveryAck(userId, payload);
                    break;
                case "call":
                    // 处理实时通话信令 (WebRTC)
                    handleCallSignal(userId, payload);
                    break;
                case "ping":
                    // 处理心跳
                    sendMessage(session, buildStatusMessage("pong", userId, true));
                    break;
                default:
                    log.warn("未知消息类型: type={}", type);
            }

        } catch (Exception e) {
            log.error("处理 WebSocket 消息异常", e);
        }
    }

    /**
     * 客户端断开连接时调用
     * 清理用户会话信息并广播离线状态
     *
     * @param session WebSocket 会话
     */
    @OnClose
    public void onClose(Session session) {
        try {
            cleanupSessionAndBroadcastOffline(session);
        } catch (Exception e) {
            log.error("处理 WebSocket 关闭异常", e);
        }
    }

    /**
     * 连接异常时调用
     * 清理异常连接并记录错误日志
     *
     * @param session WebSocket 会话
     * @param error   异常信息
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket 异常: sessionId={}", session.getId(), error);
        try {
            cleanupSessionAndBroadcastOffline(session);
            session.close();
        } catch (IOException e) {
            log.error("关闭异常连接失败", e);
        }
    }

    /**
     * 清理断开的连接，并仅在「该用户已经没有其它活跃连接」时广播离线。
     * <p>
     * 两点必须一起做，否则在线状态是错的：
     * 1) 旧连接被新连接顶掉时不能广播 offline，否则用户明明在线，别人看到的是离线；
     * 2) 网络异常断开（onError，如 RST / 心跳超时）也要走这里，否则 Redis 在线状态残留、永远假在线。
     */
    private void cleanupSessionAndBroadcastOffline(Session session) {
        Long userId = sessionUserMap.remove(session);
        if (userId == null) {
            return;
        }
        if (userId == -1L) {
            log.info("未认证会话关闭: sessionId={}", session.getId());
            return;
        }

        boolean becameOffline = false;
        synchronized (onlineUsers) {
            Session active = onlineUsers.get(userId);
            if (active == null || active.getId().equals(session.getId())) {
                onlineUsers.remove(userId);
                becameOffline = true;
            }
        }

        if (!becameOffline) {
            // 用户已经在新连接上，在线状态保持不变
            return;
        }

        if (staticImRedisUtil != null) {
            staticImRedisUtil.removeOnlineUser(userId);
        }
        log.info("用户离线: userId={}, sessionId={}", userId, session.getId());
        if (staticBroadcastService != null) {
            staticBroadcastService.broadcastOnlineStatus(userId, false);
        }
    }

    /**
     * 处理聊天消息
     * 保存消息到数据库并推送给会话中的其他用户
     * 支持ACK响应和错误处理
     *
     * @param userId  发送者用户ID
     * @param payload 消息数据
     */
    private void handleChatMessage(Long userId, Object payload) {
        Session senderSession = onlineUsers.get(userId);
        String clientMsgId = null;

        try {
            ObjectMapper mapper = MAPPER;
            Map<String, Object> messageData = mapper.convertValue(payload, new TypeReference<Map<String, Object>>() {
            });

            // 兼容 conversationId 和 sessionId 两种字段名（优先使用 conversationId）
            Object idValue = messageData.get("conversationId");
            if (idValue == null) {
                idValue = messageData.get("sessionId");
            }
            if (idValue == null) {
                log.warn("WebSocket消息缺少conversationId或sessionId字段");
                sendErrorMessage(senderSession, null, "MISSING_CONVERSATION_ID", "缺少会话ID");
                return;
            }
            Long conversationId = Long.valueOf(idValue.toString());

            // 兼容 messageType 和 type 两种字段名
            String messageType = (String) messageData.get("messageType");
            if (messageType == null) {
                messageType = (String) messageData.get("type");
            }
            if (messageType == null) {
                messageType = "TEXT";
            }

            String content = (String) messageData.get("content");

            // 获取可选参数
            String replyToMessageIdStr = messageData.get("replyToMessageId") != null
                    ? messageData.get("replyToMessageId").toString()
                    : null;
            clientMsgId = (String) messageData.get("clientMsgId");

            // 构建消息发送请求
            com.itxinfei.xfim.im.dto.message.ImMessageSendRequest request = new com.itxinfei.xfim.im.dto.message.ImMessageSendRequest();
            request.setConversationId(conversationId);
            request.setType(messageType);
            request.setContent(content);
            if (replyToMessageIdStr != null) {
                request.setReplyToMessageId(Long.valueOf(replyToMessageIdStr));
            }
            request.setClientMsgId(clientMsgId);

            // 保存消息到数据库
            com.itxinfei.xfim.im.vo.message.ImMessageVO vo = staticImMessageService.sendMessage(request, userId);
            Long messageId = vo != null ? vo.getId() : null;

            if (messageId != null) {
                // 立即返回ACK确认
                sendAckMessage(senderSession, clientMsgId, messageId);

                log.info("消息已发送: messageId={}, conversationId={}, senderId={}", messageId, conversationId, userId);
            } else {
                // 消息保存失败
                sendErrorMessage(senderSession, clientMsgId, "SAVE_FAILED", "消息保存失败");
            }

        } catch (Exception e) {
            log.error("处理聊天消息异常", e);
            // 发送错误响应给客户端
            sendErrorMessage(senderSession, clientMsgId, "PROCESS_ERROR", e.getMessage());
        }
    }

    /**
     * 发送ACK确认消息
     * 确认已收到消息并返回消息ID
     *
     * @param session     WebSocket会话
     * @param clientMsgId 客户端消息ID
     * @param messageId   服务器消息ID
     */
    private void sendAckMessage(Session session, String clientMsgId, Long messageId) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            Map<String, Object> ackMessage = new HashMap<>();
            ackMessage.put("type", "message_ack");
            ackMessage.put("clientMsgId", clientMsgId);
            ackMessage.put("messageId", messageId);
            ackMessage.put("timestamp", System.currentTimeMillis());

            sendMessage(session, ackMessage);
            log.debug("发送ACK确认: clientMsgId={}, messageId={}", clientMsgId, messageId);
        } catch (Exception e) {
            log.error("发送ACK消息失败", e);
        }
    }

    /**
     * 发送错误消息
     *
     * @param session      WebSocket会话
     * @param clientMsgId  客户端消息ID
     * @param errorCode    错误码
     * @param errorMessage 错误信息
     */
    private void sendErrorMessage(Session session, String clientMsgId, String errorCode, String errorMessage) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            Map<String, Object> errorMsg = new HashMap<>();
            errorMsg.put("type", "message_error");
            errorMsg.put("clientMsgId", clientMsgId);
            errorMsg.put("errorCode", errorCode);
            errorMsg.put("errorMessage", errorMessage);
            errorMsg.put("timestamp", System.currentTimeMillis());

            sendMessage(session, errorMsg);
            log.warn("发送错误消息: clientMsgId={}, errorCode={}, errorMessage={}",
                    clientMsgId, errorCode, errorMessage);
        } catch (Exception e) {
            log.error("发送错误消息失败", e);
        }
    }

    /**
     * 处理正在输入状态
     * 广播用户的输入状态给会话中的其他用户
     *
     * @param userId  用户ID
     * @param payload 输入状态数据
     */
    private void handleTypingStatus(Long userId, Object payload) {
        try {
            ObjectMapper mapper = MAPPER;
            Map<String, Object> typingData = mapper.convertValue(payload, new TypeReference<Map<String, Object>>() {
            });

            // 兼容 conversationId 和 sessionId 两种字段名
            Object idValue = typingData.get("conversationId");
            if (idValue == null) {
                idValue = typingData.get("sessionId");
            }
            if (idValue == null) {
                log.warn("正在输入状态消息缺少conversationId或sessionId字段");
                return;
            }
            Long conversationId = Long.valueOf(idValue.toString());

            Object isTypingValue = typingData.get("isTyping");
            boolean isTyping = isTypingValue != null && Boolean.parseBoolean(isTypingValue.toString());

            // 广播正在输入状态
            if (staticBroadcastService != null) {
                staticBroadcastService.broadcastTypingStatus(conversationId, userId, isTyping);
            }

        } catch (Exception e) {
            log.error("处理正在输入状态异常", e);
        }
    }

    /**
     * 处理通话信令 (WebRTC)
     * 转发 invite/offer/answer/candidate/reject/cancel/hangup 等信令
     * (已升级为分布式转发)
     *
     * @param userId  发送者用户ID
     * @param payload 信令数据
     */
    private void handleCallSignal(Long userId, Object payload) {
        try {
            ObjectMapper mapper = MAPPER;
            Map<String, Object> callData = mapper.convertValue(payload, new TypeReference<Map<String, Object>>() {
            });

            Object toUserIdObj = callData.get("toUserId");
            if (toUserIdObj == null) {
                return;
            }

            Long toUserId = Long.valueOf(toUserIdObj.toString());
            
            // 关键：不再直接调用 sendToUser，而是通过 BroadcastService 走分布式链路
            if (staticBroadcastService != null) {
                staticBroadcastService.sendCallSignal(toUserId, callData);
            }

        } catch (Exception e) {
            log.error("处理通话信令异常", e);
        }
    }

    /**
     * 处理认证消息
     * 验证用户身份并返回认证结果
     *
     * @param session     WebSocket会话
     * @param messageData 认证消息数据
     */
    private void handleAuthMessage(Session session, Map<String, Object> messageData) {
        try {
            String token = (String) messageData.get("token");
            Long userId = null;
            boolean isNewLogin = false;

            // 从token中解析用户ID（已移除payload中直接传userId的认证绕过漏洞）
            if (token != null && !token.isEmpty() && staticTokenService != null) {
                try {
                    userId = resolveUserId(token);
                    if (userId != null) {
                        log.info("从token解析到用户ID: userId={}", userId);
                    }
                } catch (Exception e) {
                    log.warn("从token解析用户ID失败", e);
                }
            }

            // 验证userId对应的用户是否存在
            if (userId != null && staticImUserMapper != null) {
                try {
                    com.itxinfei.xfim.common.core.domain.entity.SysUser user = staticImUserMapper.selectImUserById(userId);
                    if (user == null) {
                        log.error("认证失败：用户不存在，userId={}", userId);
                        userId = null;
                    } else {
                        log.info("用户验证通过: userId={}, username={}", userId, user.getUserName());
                    }
                } catch (Exception e) {
                    log.error("验证用户存在性失败: userId={}", userId, e);
                }
            }

            if (userId != null) {
                // 更新会话中的用户映射
                Long oldUserId = sessionUserMap.get(session);

                // 检查是否是新登录（从-1未认证状态到认证状态）
                if (oldUserId != null && oldUserId == -1L) {
                    isNewLogin = true;
                    // 移除未认证标记
                    sessionUserMap.remove(session);
                } else if (oldUserId != null && !oldUserId.equals(userId)) {
                    // 如果当前会话绑定了其他用户ID，移除旧映射
                    onlineUsers.remove(oldUserId);
                }

                // 使用同步块确保连接更新的原子性，防止竞态条件
                synchronized (onlineUsers) {
                    // 检查用户是否已存在在线连接，如果存在则关闭旧连接
                    Session oldSession = onlineUsers.get(userId);
                    if (oldSession != null && oldSession.isOpen() && !oldSession.getId().equals(session.getId())) {
                        log.info("用户已存在连接，关闭旧连接: userId={}, oldSessionId={}, newSessionId={}",
                                userId, oldSession.getId(), session.getId());
                        try {
                            // 从sessionUserMap中删除旧会话
                            sessionUserMap.remove(oldSession);
                            onlineUsers.remove(userId);
                            oldSession.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "新连接建立"));
                        } catch (IOException e) {
                            log.error("关闭旧连接异常: userId={}", userId, e);
                        }
                    }

                    // 保存用户会话
                    sessionUserMap.put(session, userId);
                    onlineUsers.put(userId, session);
                }

                // 同步更新Redis中的在线状态
                if (staticImRedisUtil != null) {
                    staticImRedisUtil.addOnlineUser(userId);
                }

                // 发送认证成功消息
                Map<String, Object> response = new HashMap<>();
                response.put("type", "auth_response");
                response.put("success", true);
                response.put("userId", userId);
                response.put("message", "认证成功");

                sendMessage(session, response);

                log.info("用户认证成功: userId={}, sessionId={}", userId, session.getId());

                // 如果是新登录（从此前状态变更为已认证），广播上线消息并推送离线消息
                if (isNewLogin && staticBroadcastService != null) {
                    staticBroadcastService.broadcastOnlineStatus(userId, true);
                    pushOfflineMessages(userId);
                }
            } else {
                // 发送认证失败消息
                Map<String, Object> response = new HashMap<>();
                response.put("type", "auth_response");
                response.put("success", false);
                response.put("message", "认证失败：无法获取有效的用户ID");

                sendMessage(session, response);

                log.warn("用户认证失败: sessionId={}, 无法获取有效用户ID", session.getId());
            }
        } catch (Exception e) {
            log.error("处理认证消息异常", e);

            // 发送认证失败消息
            try {
                Map<String, Object> response = new HashMap<>();
                response.put("type", "auth_response");
                response.put("success", false);
                response.put("message", "认证异常: " + e.getMessage());

                session.getAsyncRemote().sendText(MAPPER.writeValueAsString(response));
            } catch (Exception ex) {
                log.error("发送认证失败消息异常", ex);
            }
        }
    }

    /**
     * 处理消息已读
     * 更新消息的已读状态并广播已读回执
     *
     * @param userId  用户ID
     * @param payload 已读数据
     */
    private void handleReadReceipt(Long userId, Object payload) {
        try {
            ObjectMapper mapper = MAPPER;
            Map<String, Object> readData = mapper.convertValue(payload, new TypeReference<Map<String, Object>>() {
            });

            // 兼容 conversationId 和 sessionId 两种字段名
            Object idValue = readData.get("conversationId");
            if (idValue == null) {
                idValue = readData.get("sessionId");
            }
            if (idValue == null) {
                log.warn("消息已读数据缺少conversationId或sessionId字段");
                return;
            }
            Long conversationId = Long.valueOf(idValue.toString());

            @SuppressWarnings("unchecked")
            List<Long> messageIds = (List<Long>) readData.get("messageIds");

            // 更新消息状态为已读，broadcast=true由Service层统一处理广播逻辑
            if (messageIds != null && !messageIds.isEmpty()) {
                staticImMessageService.markAsRead(conversationId, userId, messageIds, true);
            } else {
                // 前端只报"我打开/看完了这个会话"（没有逐条 ID），走会话级已读，否则这里会静默 return
                staticImMessageService.markConversationRead(conversationId, userId, true);
            }

            log.info("消息已读: conversationId={}, userId={}", conversationId, userId);

        } catch (Exception e) {
            log.error("处理消息已读异常", e);
        }
    }

    /**
     * 处理消息送达确认 (对方收到消息后发送的 ACK)
     * 验证接收者身份并更新消息状态为 DELIVERED
     *
     * @param userId  接收者用户ID
     * @param payload 送达确认数据 (包含 messageId)
     */
    private void handleDeliveryAck(Long userId, Object payload) {
        try {
            ObjectMapper mapper = MAPPER;
            Map<String, Object> ackData = mapper.convertValue(payload, new TypeReference<Map<String, Object>>() {
            });

            Object messageIdObj = ackData.get("messageId");
            if (messageIdObj == null) {
                log.warn("消息送达确认缺少messageId字段: userId={}", userId);
                return;
            }
            Long messageId = Long.valueOf(messageIdObj.toString());

            // 调用 Service 层确认消息送达
            if (staticImMessageService != null) {
                staticImMessageService.confirmMessageDelivery(messageId, userId);
                log.info("消息送达确认: messageId={}, receiverId={}", messageId, userId);
            }

        } catch (Exception e) {
            log.error("处理消息送达确认异常", e);
        }
    }

    /**
     * 构建状态消息
     * 创建标准格式的状态消息对象
     *
     * @param type   消息类型
     * @param userId 用户ID
     * @param data   消息数据
     * @return 状态消息 Map
     */
    private Map<String, Object> buildStatusMessage(String type, Long userId, Object data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", type);
        message.put("userId", userId);
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());
        return message;
    }

    /**
     * 发送消息给指定会话
     * 将消息对象序列化为 JSON 并发送给指定的 WebSocket 会话
     *
     * @param session WebSocket 会话
     * @param message 消息对象
     */
    private void sendMessage(Session session, Object message) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            String messageJson = MAPPER.writeValueAsString(message);
            sendTextToSession(session, messageJson);
        } catch (Exception e) {
            log.error("发送消息异常", e);
        }
    }

    /**
     * 向指定会话发送文本消息（串行化，避免并发写导致 TEXT_FULL_WRITING）
     *
     * @param session     WebSocket 会话
     * @param messageJson JSON 格式消息
     */
    public static void sendTextToSession(Session session, String messageJson) {
        if (session == null || !session.isOpen()) {
            return;
        }
        synchronized (session) {
            if (!session.isOpen()) {
                return;
            }
            try {
                session.getBasicRemote().sendText(messageJson);
            } catch (Exception e) {
                log.error("发送消息失败: sessionId={}", session.getId(), e);
            }
        }
    }

    /**
     * 广播消息给所有在线用户
     * 遍历所有在线用户的 WebSocket 会话并发送消息
     *
     * @param messageJson JSON 格式的消息内容
     */
    public static void broadcastToAllOnline(String messageJson) {
        List<Session> sessions = new ArrayList<>(onlineUsers.values());
        for (Session session : sessions) {
            sendTextToSession(session, messageJson);
        }
    }

    /**
     * 获取在线用户数
     * 统计当前在线用户的总数
     *
     * @return 在线用户数量
     */
    public static int getOnlineUserCount() {
        return onlineUsers.size();
    }

    /**
     * 检查用户是否在线
     * 判断指定用户是否建立了 WebSocket 连接
     *
     * @param userId 用户ID
     * @return true 如果用户在线，否则 false
     */
    public static boolean isUserOnline(Long userId) {
        return onlineUsers.containsKey(userId);
    }

    /**
     * 获取所有在线用户ID
     * 返回当前所有在线用户的 ID 集合
     *
     * @return 在线用户 ID 集合
     */
    public static Set<Long> getOnlineUserIds() {
        return new HashSet<>(onlineUsers.keySet());
    }

    /**
     * 发送消息给指定用户
     * 向指定在线用户发送消息，如果用户不在线则忽略
     *
     * @param userId  目标用户ID
     * @param message 消息对象
     */
    public static void sendToUser(Long userId, Object message) {
        Session session = onlineUsers.get(userId);
        if (session != null && session.isOpen()) {
            try {
                String messageJson = MAPPER.writeValueAsString(message);
                sendTextToSession(session, messageJson);
            } catch (Exception e) {
                log.error("发送消息给用户失败: userId={}", userId, e);
            }
        }
    }

    // ==================== WebRTC 视频通话信令支持 ====================

    /**
     * 发送通话通知
     * 通知被叫方有来电
     *
     * @param calleeId 接收者ID
     * @param callId   通话ID
     * @param callType 通话类型 VIDEO/VOICE
     * @param callerId 发起者ID
     */
    public static void sendCallNotification(Long calleeId, Long callId, String callType, Long callerId) {
        try {
            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "incoming_call");
            notification.put("callId", callId);
            notification.put("callType", callType);
            notification.put("callerId", callerId);
            notification.put("timestamp", System.currentTimeMillis());

            // 获取发起者信息
            if (staticImUserMapper != null) {
                try {
                    com.itxinfei.xfim.common.core.domain.entity.SysUser caller = staticImUserMapper.selectImUserById(callerId);
                    if (caller != null) {
                        notification.put("callerName",
                                caller.getNickName() != null ? caller.getNickName() : caller.getUserName());
                        notification.put("callerAvatar", caller.getAvatar());
                    }
                } catch (Exception e) {
                    log.warn("获取发起者信息失败: callerId={}", callerId, e);
                }
            }

            sendToUser(calleeId, notification);
            log.info("发送通话通知: calleeId={}, callId={}, type={}", calleeId, callId, callType);

        } catch (Exception e) {
            log.error("发送通话通知失败", e);
        }
    }

    /**
     * 发送WebRTC信令消息
     * 转发offer/answer/ice-candidate等信令给通话对端
     *
     * @param callId     通话ID
     * @param fromUserId 发送者用户ID
     * @param signalType 信令类型 offer/answer/ice-candidate/hangup
     * @param signalData 信令数据（JSON字符串）
     */
    public static void sendWebRTCSignal(Long callId, Long fromUserId, String signalType, String signalData) {
        try {
            Map<String, Object> signalMessage = new HashMap<>();
            signalMessage.put("type", "webrtc_signal");
            signalMessage.put("callId", callId);
            signalMessage.put("signalType", signalType);
            signalMessage.put("fromUserId", fromUserId);
            signalMessage.put("signalData", signalData);
            signalMessage.put("timestamp", System.currentTimeMillis());

            // 关键：从 signalData 中尝试解析 toUserId 或者通过 CallId 寻找对端
            // 这里我们采取更通用的做法：将信令转发给除了发送者之外的通话参与者
            
            if (staticBroadcastService != null) {
                // 如果是 P2P 通话，通常对端 ID 会包含在 signalData 的 JSON 中，或者由业务逻辑持有
                // 暂时发送给分布式链路处理
                staticBroadcastService.sendCallSignal(null, signalMessage); 
                // 注意：这里传入 null 为 toUserId 意味着让 BroadcastService 根据 callId 内部查找或广播
                // 建议在 Controller 层直接调用 broadcastService.sendCallSignal(toUserId, ...)
            } else {
                broadcastToAllOnline(MAPPER.writeValueAsString(signalMessage));
            }

            log.debug("转发WebRTC信令: callId={}, type={}, from={}", callId, signalType, fromUserId);

        } catch (Exception e) {
            log.error("转发WebRTC信令失败", e);
        }
    }

    /**
     * 发送通话状态变化通知
     * 通知通话参与者通话状态变化
     *
     * @param callId   通话ID
     * @param callerId 发起者ID
     * @param calleeId 接收者ID
     * @param status   新状态
     */
    public static void sendCallStatusUpdate(Long callId, Long callerId, Long calleeId, String status) {
        try {
            Map<String, Object> statusUpdate = new HashMap<>();
            statusUpdate.put("type", "call_status");
            statusUpdate.put("callId", callId);
            statusUpdate.put("status", status);
            statusUpdate.put("timestamp", System.currentTimeMillis());

            // 发送给双方
            sendToUser(callerId, statusUpdate);
            sendToUser(calleeId, statusUpdate);

            log.info("发送通话状态通知: callId={}, status={}", callId, status);

        } catch (Exception e) {
            log.error("发送通话状态通知失败", e);
        }
    }

    /**
     * 推送离线消息
     * <p>
     * 用户上线时异步推送离线期间收到的消息
     * 确保消息不丢失，提升系统可靠性
     * </p>
     *
     * @param userId 用户ID
     */
    private void pushOfflineMessages(Long userId) {
        if (staticOfflineMessageService != null) {
            CompletableFuture.runAsync(() -> {
                try {
                    int count = staticOfflineMessageService.pushAndClearOfflineMessages(userId);
                    log.info("推送离线消息完成: userId={}, count={}", userId, count);
                } catch (Exception e) {
                    log.error("推送离线消息失败: userId={}", userId, e);
                }
            });
        }
    }

    /**
     * 自定义 WebSocket 配置器
     * 用于在握手阶段获取 HTTP 请求，验证 JWT token 和 Origin 白名单
     */
    public static class WebSocketConfigurator extends ServerEndpointConfig.Configurator {
        
        private static final Logger log = LoggerFactory.getLogger(WebSocketConfigurator.class);
        
        // Origin 白名单由 ImWebSocketEndpoint#setAllowedOrigins 从配置注入，见 staticAllowedOrigins
        
        @Override
        public void modifyHandshake(ServerEndpointConfig sec, HandshakeRequest request, HandshakeResponse response) {
            // 1. 验证 Origin 白名单
            List<String> origins = request.getHeaders().get("Origin");
            String origin = (origins != null && !origins.isEmpty()) ? origins.get(0) : null;
            
            if (origin == null || origin.isEmpty()) {
                log.warn("WebSocket 握手失败: Origin 为空");
                throw new RuntimeException("Origin 不能为空");
            }
            
            if (!isOriginAllowed(origin)) {
                log.warn("WebSocket 握手失败: Origin 不在白名单中, origin={}", origin);
                throw new RuntimeException("Origin 不在白名单中");
            }
            
            // 2. 从 header 或 cookie 获取 JWT token
            String token = extractTokenFromRequest(request);
            if (token == null || token.isEmpty()) {
                log.warn("WebSocket 握手失败: 缺少 token");
                throw new RuntimeException("缺少认证 token");
            }
            
            // 3. 验证 token（这里只是提取，实际验证在 onOpen 中进行）
            // 将 token 存储到用户属性中，供 onOpen 使用
            sec.getUserProperties().put("token", token);
            
            // 4. 设置安全响应头
            response.getHeaders().put("X-Content-Type-Options", Arrays.asList("nosniff"));
            response.getHeaders().put("X-Frame-Options", Arrays.asList("DENY"));
            response.getHeaders().put("X-XSS-Protection", Arrays.asList("1; mode=block"));
            
            log.info("WebSocket 握手成功: origin={}", origin);
        }
        
        /**
         * 检查 Origin 是否在白名单中
         */
        private boolean isOriginAllowed(String origin) {
            Set<String> allowed = staticAllowedOrigins;

            // 隔离内网环境可配 * 跳过校验
            if (allowed.contains("*")) {
                return true;
            }

            // 检查精确匹配
            if (allowed.contains(origin)) {
                return true;
            }

            // 检查通配符匹配（如 *.example.com）
            for (String allowedOrigin : allowed) {
                if (allowedOrigin.startsWith("*.") && origin.endsWith(allowedOrigin.substring(2))) {
                    return true;
                }
            }

            return false;
        }

        /**
         * 从 HTTP 请求中提取 JWT token
         * 优先从 Authorization header 获取，其次从 cookie / query 获取
         * （浏览器 WebSocket 无法自定义请求头，前端只能把 token 放在 ?token=）
         */
        private String extractTokenFromRequest(HandshakeRequest request) {
            // 1. 尝试从 Authorization header 获取
            List<String> authHeaders = request.getHeaders().get("Authorization");
            if (authHeaders != null && !authHeaders.isEmpty()) {
                String authHeader = authHeaders.get(0);
                if (authHeader.startsWith("Bearer ")) {
                    return authHeader.substring(7);
                }
            }
            
            // 2. 尝试从 cookie 获取
            String cookieHeader = request.getHeaders().get("Cookie") != null 
                    ? request.getHeaders().get("Cookie").get(0) : null;
            if (cookieHeader != null) {
                String[] cookies = cookieHeader.split(";");
                for (String cookie : cookies) {
                    String[] parts = cookie.trim().split("=");
                    if (parts.length == 2 && "token".equals(parts[0])) {
                        return parts[1];
                    }
                }
            }
            
            // 3. 尝试从查询参数获取（兼容旧版本）
            String query = request.getQueryString();
            if (query != null) {
                String[] params = query.split("&");
                for (String param : params) {
                    if (param.startsWith("token=")) {
                        return param.substring(6);
                    }
                }
            }
            
            return null;
        }
    }
}