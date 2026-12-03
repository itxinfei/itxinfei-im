package com.itxinfei.xfim.im.listener;

import com.itxinfei.xfim.im.service.ImWebSocketBroadcastService;
import com.itxinfei.xfim.im.vo.message.ImMessageVO;
import com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint;
import com.itxinfei.xfim.im.websocket.WsFrame;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import java.util.HashMap;
import java.util.Map;

/**
 * 消息发送事件监听器
 * 负责将落库成功的消息异步通过 WebSocket 推送给目标用户，并给发送者返回 ACK
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageSendListener {

    private final ImWebSocketBroadcastService broadcastService;

    @Async("messageTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMessageSendEvent(MessageSendEvent event) {
        ImMessageVO messageVO = event.getMessageVO();
        Long senderId = messageVO.getSenderId();

        // 1. 给发送者返回 SEND_ACK
        WsFrame ackFrame = new WsFrame();
        ackFrame.setType("MESSAGE");
        ackFrame.setAction("SEND_ACK");
        ackFrame.setRequestId(event.getClientRequestId());
        
        Map<String, Object> ackData = new HashMap<>();
        ackData.put("msgId", messageVO.getId());
        ackData.put("seq", messageVO.getSeq());
        ackData.put("timestamp", messageVO.getTimestamp());
        ackData.put("clientMsgId", messageVO.getClientMsgId());
        ackFrame.setData(ackData);

        ImWebSocketEndpoint.sendToUser(senderId, ackFrame);

        // 2. 向会话成员推送新消息
        // 统一走 {@code {type:"message", data:{...}}} 这一套帧格式（与撤回/编辑/已读一致，带 senderName 和明文 content），
        // 服务端内部已排除发送者本人，并通过 Redis 分发给其它节点；原先这里直接 sendToUser 推 VO 帧，
        // 既和广播服务两套协议并存，又多实例部署下只推本节点在线的成员。
        try {
            broadcastService.broadcastMessageToConversation(messageVO.getConversationId(), messageVO.getId(), senderId);
        } catch (Exception e) {
            log.error("推送新消息失败: conversationId={}, messageId={}", messageVO.getConversationId(), messageVO.getId(), e);
        }
    }
}
