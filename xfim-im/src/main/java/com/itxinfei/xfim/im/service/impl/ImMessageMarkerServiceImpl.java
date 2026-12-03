package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.domain.ImMessageMarker;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMarkerMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.security.ImConversationAccessHelper;
import com.itxinfei.xfim.im.service.ImMessageMarkerService;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.itxinfei.xfim.im.constant.SystemConstants.*;
import com.itxinfei.xfim.im.service.ImWebSocketBroadcastService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.marker.ImMessageMarkerVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 消息标记服务实现
 *
 * @author itxinfei
 */
@Service
public class ImMessageMarkerServiceImpl implements ImMessageMarkerService {

    private static final Logger logger = LoggerFactory.getLogger(ImMessageMarkerServiceImpl.class);

    @Autowired
    private ImMessageMarkerMapper messageMarkerMapper;

    @Autowired
    private ImMessageMapper messageMapper;

    @Autowired
    private ImConversationMapper conversationMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Autowired
    private ImConversationAccessHelper conversationAccessHelper;

    @Autowired
    private MessageEncryptionUtil encryptionUtil;

    @Autowired
    private ImWebSocketBroadcastService webSocketBroadcastService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long markMessage(Long messageId, String markerType, String color, Long userId) {
        // 检查消息是否存在
        ImMessage message = messageMapper.selectById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }
        // 只能标记自己所在会话的消息，否则凭 messageId 就能把别人消息的内容摘录进自己的标记列表
        if (!conversationAccessHelper.isMember(userId, message.getConversationId())) {
            throw new BusinessException("无权标记该消息");
        }

        // 检查是否已标记
        ImMessageMarker existMarker = messageMarkerMapper.selectByMessageAndUser(messageId, userId);
        if (existMarker != null) {
            // 更新标记类型
            existMarker.setMarkerType(markerType);
            existMarker.setColor(color);
            existMarker.setUpdateTime(LocalDateTime.now());
            messageMarkerMapper.updateById(existMarker);
            return existMarker.getId();
        }

        // 创建新标记
        ImMessageMarker marker = new ImMessageMarker();
        marker.setMessageId(messageId);
        marker.setConversationId(message.getConversationId());
        marker.setUserId(userId);
        marker.setMarkerType(markerType);
        marker.setColor(color);
        marker.setTodoStatus(STATUS_PENDING);
        marker.setCreateTime(LocalDateTime.now());
        marker.setUpdateTime(LocalDateTime.now());

        messageMarkerMapper.insert(marker);

        logger.info("标记消息成功: messageId={}, markerType={}, userId={}", messageId, markerType, userId);
        return marker.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unmarkMessage(Long messageId, String markerType, Long userId) {
        messageMarkerMapper.delete(
                new LambdaQueryWrapper<ImMessageMarker>()
                        .eq(ImMessageMarker::getMessageId, messageId)
                        .eq(ImMessageMarker::getUserId, userId)
                        .eq(markerType != null, ImMessageMarker::getMarkerType, markerType)
        );

        logger.info("取消标记成功: messageId={}, markerType={}, userId={}", messageId, markerType, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long setTodoReminder(Long messageId, LocalDateTime remindTime, String remark, Long userId) {
        // 检查消息是否存在
        ImMessage message = messageMapper.selectById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }
        // 同样要求是当前用户所在会话的消息
        if (!conversationAccessHelper.isMember(userId, message.getConversationId())) {
            throw new BusinessException("无权标记该消息");
        }

        // 检查是否已有待办标记
        ImMessageMarker existMarker = messageMarkerMapper.selectByMessageAndUser(messageId, userId);
        if (existMarker != null && MARKER_TYPE_TODO.equals(existMarker.getMarkerType())) {
            // 更新提醒时间
            existMarker.setRemindTime(remindTime);
            existMarker.setRemark(remark);
            existMarker.setUpdateTime(LocalDateTime.now());
            messageMarkerMapper.updateById(existMarker);
            return existMarker.getId();
        }

        // 创建新待办标记
        ImMessageMarker marker = new ImMessageMarker();
        marker.setMessageId(messageId);
        marker.setConversationId(message.getConversationId());
        marker.setUserId(userId);
        marker.setMarkerType(MARKER_TYPE_TODO);
        marker.setRemindTime(remindTime);
        marker.setRemark(remark);
        marker.setTodoStatus(STATUS_PENDING);
        marker.setCreateTime(LocalDateTime.now());
        marker.setUpdateTime(LocalDateTime.now());

        messageMarkerMapper.insert(marker);

        logger.info("设置待办提醒成功: messageId={}, remindTime={}, userId={}", messageId, remindTime, userId);
        return marker.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeTodo(Long markerId, Long userId) {
        ImMessageMarker marker = messageMarkerMapper.selectById(markerId);
        if (marker == null) {
                    BusinessExceptionHelper.throwMarkerNotFound();
                }
                if (!marker.getUserId().equals(userId)) {
                    BusinessExceptionHelper.throwNoPermission("无权限操作此待办");
                }

        marker.setTodoStatus("DONE");
        marker.setDoneTime(LocalDateTime.now());
        marker.setUpdateTime(LocalDateTime.now());
        messageMarkerMapper.updateById(marker);

        logger.info("完成待办成功: markerId={}", markerId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reopenTodo(Long markerId, Long userId) {
        ImMessageMarker marker = messageMarkerMapper.selectById(markerId);
        if (marker == null) {
            throw new BusinessException("标记不存在");
        }

        if (!marker.getUserId().equals(userId)) {
            throw new BusinessException("无权限操作此待办");
        }

        marker.setTodoStatus(STATUS_PENDING);
        marker.setDoneTime(null);
        marker.setUpdateTime(LocalDateTime.now());
        messageMarkerMapper.updateById(marker);

        logger.info("重启待办成功: markerId={}", markerId);
    }

    @Override
    public List<ImMessageMarkerVO> getUserMarkers(Long userId, String markerType) {
        List<ImMessageMarker> markers = messageMarkerMapper.selectUserMarkers(userId, markerType);
        if (markers == null || markers.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量加载消息信息
        List<Long> messageIds = markers.stream().map(ImMessageMarker::getMessageId).distinct().collect(Collectors.toList());
        Map<Long, ImMessage> messageMap = new HashMap<>();
        if (!messageIds.isEmpty()) {
            List<ImMessage> messages = messageMapper.selectImMessageListByIds(messageIds);
            for (ImMessage msg : messages) {
                messageMap.put(msg.getId(), msg);
            }
        }

        // 批量加载发送者信息
        List<Long> senderIds = messageMap.values().stream().map(ImMessage::getSenderId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> senderMap = new HashMap<>();
        if (!senderIds.isEmpty()) {
            List<SysUser> senders = userMapper.selectImUserListByIds(senderIds);
            for (SysUser sender : senders) {
                senderMap.put(sender.getUserId(), sender);
            }
        }

        // 批量加载会话信息
        List<Long> convIds = markers.stream().map(ImMessageMarker::getConversationId).distinct().collect(Collectors.toList());
        Map<Long, ImConversation> convMap = new HashMap<>();
        if (!convIds.isEmpty()) {
            for (Long convId : convIds) {
                ImConversation conv = conversationMapper.selectById(convId);
                if (conv != null) {
                    convMap.put(convId, conv);
                }
            }
        }

        return markers.stream().map(marker -> {
            ImMessageMarkerVO vo = new ImMessageMarkerVO();
            BeanUtils.copyProperties(marker, vo);

            ImMessage message = messageMap.get(marker.getMessageId());
            if (message != null) {
                if (message.getIsDeleted() != null && message.getIsDeleted() == 1) {
                    // 已标记删除的消息在标记列表里也不能再露出原文
                    vo.setMessagePreview("[消息已删除]");
                } else if (message.getIsRevoked() != null && message.getIsRevoked() == 1) {
                    // 已撤回的消息统一显示占位，标记列表不能成为绕回原文的入口
                    vo.setMessagePreview("[消息已撤回]");
                } else {
                    // content 落库是密文，预览前必须解密，否则截出来的是乱码
                    String content = encryptionUtil.decryptMessage(message.getContent());
                    if (content != null && content.length() > 50) {
                        content = content.substring(0, 50) + "...";
                    }
                    vo.setMessagePreview(content);
                }
                vo.setSenderId(message.getSenderId());

                SysUser sender = senderMap.get(message.getSenderId());
                if (sender != null) {
                    vo.setSenderName(sender.getNickName());
                }
            }

            ImConversation conversation = convMap.get(marker.getConversationId());
            if (conversation != null) {
                vo.setConversationName(conversation.getName());
            }

            if (marker.getRemindTime() != null) {
                vo.setIsExpired(marker.getRemindTime().isBefore(LocalDateTime.now()));
            }

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ImMessageMarkerVO> getMessageMarkers(Long messageId, Long userId) {
        // 谁标记了这条消息本身也是敏感信息，先确认调用者是该会话成员
        ImMessage message = messageMapper.selectById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }
        if (!conversationAccessHelper.isMember(userId, message.getConversationId())) {
            throw new BusinessException("无权查看该消息的标记");
        }

        List<ImMessageMarker> markers = messageMarkerMapper.selectByMessageId(messageId);

        return markers.stream().map(marker -> {
            ImMessageMarkerVO vo = new ImMessageMarkerVO();
            BeanUtils.copyProperties(marker, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public Integer getUserTodoCount(Long userId) {
        Integer count = messageMarkerMapper.countUserTodos(userId);
        return count != null ? count : 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int processPendingReminders() {
        List<ImMessageMarker> markers = messageMarkerMapper.selectPendingReminders(LocalDateTime.now());

        int processed = 0;
        for (ImMessageMarker marker : markers) {
            try {
                // 发送提醒通知 - 需要实现WebSocket推送
                // webSocketBroadcastService.broadcastMessageToConversation(
                //         marker.getConversationId(), marker.getMessageId(), marker.getUserId());
                processed++;
            } catch (Exception e) {
                logger.error("发送待办提醒失败: markerId={}", marker.getId(), e);
            }
        }

        if (processed > 0) {
            logger.info("处理待办提醒完成: count={}", processed);
        }

        return processed;
    }
}
