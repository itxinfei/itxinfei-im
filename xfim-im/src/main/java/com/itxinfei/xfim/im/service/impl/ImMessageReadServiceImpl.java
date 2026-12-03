package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.domain.ImMessageRead;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImMessageReadMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImMessageReadService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;
import com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint;
import com.itxinfei.xfim.im.vo.message.ImMessageReadDetailVO;
import com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 消息已读回执服务实现
 *
 * @author itxinfei
 */
@Service
public class ImMessageReadServiceImpl implements ImMessageReadService {

    private static final tools.jackson.databind.ObjectMapper OBJECT_MAPPER = new tools.jackson.databind.ObjectMapper();

    private static final Logger log = LoggerFactory.getLogger(ImMessageReadServiceImpl.class);

    private static final String READ_TYPE_MANUAL = "MANUAL";
    private static final String DEVICE_TYPE_WEB = "WEB";
    private static final String CONVERSATION_TYPE_GROUP = "GROUP";

    @Autowired
    private ImMessageReadMapper messageReadMapper;

    @Autowired
    private ImMessageMapper messageMapper;

    @Autowired
    private ImConversationMapper conversationMapper;

    @Autowired
    private ImConversationMemberMapper conversationMemberMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Autowired
    private MessageEncryptionUtil encryptionUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markMessageAsRead(Long conversationId, Long messageId, Long userId) {
        // 验证消息是否存在
        ImMessage message = messageMapper.selectImMessageById(messageId);
        if (message == null) {
            log.warn("消息不存在: messageId={}", messageId);
            return;
        }

        // 验证用户是否是该会话的成员
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            log.warn("用户不是会话成员: conversationId={}, userId={}", conversationId, userId);
            return;
        }

        // 不能标记自己发送的消息为已读
        if (message.getSenderId().equals(userId)) {
            return;
        }

        // 检查是否已经标记过已读
        ImMessageRead existing = messageReadMapper.selectByMessageIdAndUserId(messageId, userId);
        if (existing != null) {
            log.debug("消息已标记为已读: messageId={}, userId={}", messageId, userId);
            return;
        }

        // 创建已读记录，捕获并发插入的唯一键冲突
        ImMessageRead messageRead = new ImMessageRead();
        messageRead.setMessageId(messageId);
        messageRead.setUserId(userId);
        messageRead.setConversationId(conversationId);
        messageRead.setReadTime(LocalDateTime.now());
        messageRead.setReadType(READ_TYPE_MANUAL);
        messageRead.setDeviceType(DEVICE_TYPE_WEB);
        messageRead.setCreateTime(LocalDateTime.now());

        try {
            messageReadMapper.insertImMessageRead(messageRead);

            // 更新会话成员的未读数
            conversationMemberMapper.decrementUnreadCount(conversationId, userId, 1);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发插入导致重复，忽略
            log.debug("消息已读记录并发插入已存在: messageId={}, userId={}", messageId, userId);
        }

        // 广播已读状态给发送者
        broadcastReadStatus(messageId, userId, message.getSenderId());

        log.debug("标记消息已读: messageId={}, userId={}, senderId={}", messageId, userId, message.getSenderId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markMessagesAsRead(Long conversationId, List<Long> messageIds, Long userId) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }

        // 验证用户是否是该会话的成员
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            log.warn("用户不是会话成员: conversationId={}, userId={}", conversationId, userId);
            return;
        }

        // 批量查询需要标记的消息，排除自己发送的和已标记的
        List<ImMessage> messagesToMark = messageMapper.selectList(
            new LambdaQueryWrapper<ImMessage>()
                .in(ImMessage::getId, messageIds)
                .ne(ImMessage::getSenderId, userId)  // 排除自己发送的
        );

        if (messagesToMark.isEmpty()) {
            log.debug("没有需要标记为已读的消息");
            return;
        }

        // 批量查询已标记的消息ID
        List<Long> messageIdList = messagesToMark.stream()
            .map(ImMessage::getId)
            .collect(Collectors.toList());

        List<ImMessageRead> existingReads = messageReadMapper.selectList(
            new LambdaQueryWrapper<ImMessageRead>()
                .in(ImMessageRead::getMessageId, messageIdList)
                .eq(ImMessageRead::getUserId, userId)
        );

        Set<Long> alreadyReadMessageIds = existingReads.stream()
            .map(ImMessageRead::getMessageId)
            .collect(Collectors.toSet());

        // 过滤出未标记的消息
        LocalDateTime now = LocalDateTime.now();
        List<ImMessageRead> newReadRecords = messagesToMark.stream()
            .filter(msg -> !alreadyReadMessageIds.contains(msg.getId()))
            .map(msg -> {
                ImMessageRead read = new ImMessageRead();
                read.setMessageId(msg.getId());
                read.setUserId(userId);
                read.setConversationId(conversationId);
                read.setReadTime(now);
                read.setReadType(READ_TYPE_MANUAL);
                read.setDeviceType(DEVICE_TYPE_WEB);
                read.setCreateTime(now);
                return read;
            })
            .collect(Collectors.toList());

        if (!newReadRecords.isEmpty()) {
            // 批量插入
            messageReadMapper.batchInsertImMessageRead(newReadRecords);

            // 批量更新会话成员的未读数
            int unreadDecrement = newReadRecords.size();
            if (member.getUnreadCount() != null && member.getUnreadCount() > 0) {
                conversationMemberMapper.decrementUnreadCount(conversationId, userId, unreadDecrement);
            }

            // 广播已读状态（异步）
            for (ImMessage message : messagesToMark) {
                if (!alreadyReadMessageIds.contains(message.getId())) {
                    broadcastReadStatus(message.getId(), userId, message.getSenderId());
                }
            }
        }

        log.debug("批量标记消息已读完成: conversationId={}, userId={}, count={}",
            conversationId, userId, newReadRecords.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markConversationAsRead(Long conversationId, Long upToMessageId, Long userId) {
        // 验证会话是否存在
        ImConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            BusinessExceptionHelper.throwConversationNotFound();
        }

        // 验证用户是否是该会话的成员
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotAllowed("用户不是会话成员");
        }

        // 如果未指定消息ID，获取会话最新消息ID
        Long actualUpToMessageId = upToMessageId;
        if (actualUpToMessageId == null) {
            LambdaQueryWrapper<ImMessage> queryWrapper = new LambdaQueryWrapper<ImMessage>()
                    .eq(ImMessage::getConversationId, conversationId)
                    .orderByDesc(ImMessage::getId)
                    .last("1");
            ImMessage latestMessage = messageMapper.selectOne(queryWrapper);
            if (latestMessage != null) {
                actualUpToMessageId = latestMessage.getId();
            }
        }

        // 获取需要标记为已读的消息列表
        List<ImMessage> messagesToMark = getMessagesToMarkAsRead(conversationId, userId, actualUpToMessageId);
        if (messagesToMark.isEmpty()) {
            return;
        }

        // 过滤掉自己发送的消息
        List<Long> messageIds = messagesToMark.stream()
                .filter(m -> !m.getSenderId().equals(userId))
                .map(ImMessage::getId)
                .collect(Collectors.toList());

        if (!messageIds.isEmpty()) {
            // 批量插入已读记录（1次INSERT替代N次）
            LocalDateTime now = LocalDateTime.now();
            List<ImMessageRead> readRecords = messageIds.stream().map(messageId -> {
                ImMessageRead record = new ImMessageRead();
                record.setMessageId(messageId);
                record.setUserId(userId);
                record.setConversationId(conversationId);
                record.setReadTime(now);
                record.setReadType(READ_TYPE_MANUAL);
                record.setDeviceType(DEVICE_TYPE_WEB);
                record.setCreateTime(now);
                return record;
            }).collect(Collectors.toList());

            try {
                messageReadMapper.batchInsertImMessageRead(readRecords);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                // 部分记录已存在（并发场景），忽略
                log.debug("批量标记已读部分记录已存在: conversationId={}, userId={}", conversationId, userId);
            }
        }

        // 清零未读数
        conversationMemberMapper.updateUnreadCount(conversationId, userId, 0);
        conversationMemberMapper.updateLastReadMessageId(conversationId, userId, upToMessageId);

        log.debug("标记会话所有消息已读: conversationId={}, userId={}, count={}",
            conversationId, userId, messagesToMark.size());
    }

    @Override
    public ImMessageReadStatusVO getMessageReadStatus(Long messageId, Long senderId) {
        // 验证权限
        ImMessage message = messageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        if (!message.getSenderId().equals(senderId)) {
            throw new BusinessException("只有发送者可以查看已读状态");
        }

        ImMessageReadStatusVO status = new ImMessageReadStatusVO();
        status.setMessageId(messageId);
        status.setConversationId(message.getConversationId());
        status.setCanViewReadStatus(true);

        // 获取会话信息以确定总人数
        ImConversation conversation = conversationMapper.selectById(message.getConversationId());
        if (conversation == null) {
            BusinessExceptionHelper.throwConversationNotFound();
        }

        int totalCount;
        if (CONVERSATION_TYPE_GROUP.equals(conversation.getType())) {
            // 群聊：获取群组成员数
            List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(conversation.getId());
            totalCount = members.size();
        } else {
            // 私聊：总共2人
            totalCount = 2;
        }

        // 获取已读记录
        List<ImMessageRead> readRecords = messageReadMapper.selectImMessageReadList(
            new ImMessageRead() {{ setMessageId(messageId); }}
        );
        int readCount = readRecords.size();

        status.setTotalCount(totalCount);
        status.setReadCount(readCount);
        status.setUnreadCount(totalCount - readCount);

        if (totalCount > 0) {
            status.setReadPercent((readCount * 100) / totalCount);
        } else {
            status.setReadPercent(0);
        }

        status.setAllRead(readCount >= totalCount);

        // 批量加载已读用户信息（消除 N+1 查询）
        if (!readRecords.isEmpty()) {
            List<Long> readUserIds = readRecords.stream()
                    .map(ImMessageRead::getUserId).distinct().collect(Collectors.toList());
            Map<Long, SysUser> userMap = userMapper.selectImUserListByIds(readUserIds).stream()
                    .collect(Collectors.toMap(SysUser::getUserId, u -> u, (a, b) -> a));

            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (ImMessageRead read : readRecords) {
                if (count >= 3) { break; }
                SysUser user = userMap.get(read.getUserId());
                if (user != null) {
                    if (count > 0) { sb.append("、"); }
                    sb.append(user.getNickName() != null ? user.getNickName() : user.getUserName());
                    count++;
                }
            }
            if (readRecords.size() > 3) {
                sb.append("等").append(readRecords.size()).append("人");
            }
            status.setRecentReadUsers(sb.toString());

            // 获取已读用户头像列表（最多5个）
            List<com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO.ReadUserAvatar> avatars = new ArrayList<>();
            int avatarCount = Math.min(5, readRecords.size());
            for (int i = 0; i < avatarCount; i++) {
                ImMessageRead read = readRecords.get(i);
                SysUser user = userMap.get(read.getUserId());
                if (user != null) {
                    com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO.ReadUserAvatar avatar =
                        new com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO.ReadUserAvatar();
                    avatar.setUserId(user.getUserId());
                    avatar.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());
                    avatar.setAvatar(user.getAvatar());
                    avatar.setReadTime(read.getReadTime());
                    avatars.add(avatar);
                }
            }
            status.setReadUserAvatars(avatars);
        }

        return status;
    }

    @Override
    public ImMessageReadDetailVO getMessageReadDetail(Long messageId, Long senderId) {
        // 验证权限
        ImMessage message = messageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        if (!message.getSenderId().equals(senderId)) {
            throw new BusinessException("只有发送者可以查看已读详情");
        }

        ImMessageReadDetailVO detail = new ImMessageReadDetailVO();
        detail.setMessageId(messageId);
        detail.setConversationId(message.getConversationId());
        detail.setSendTime(message.getCreateTime());

        // 解密消息内容预览
        try {
            String content = encryptionUtil.decryptMessage(message.getContent());
            if (content != null && content.length() > 50) {
                detail.setMessagePreview(content.substring(0, 50) + "...");
            } else {
                detail.setMessagePreview(content);
            }
        } catch (Exception e) {
            detail.setMessagePreview("[消息内容]");
        }

        // 获取会话成员
        List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(message.getConversationId());
        detail.setTotalCount(members.size());

        // 获取已读记录
        List<ImMessageRead> readRecords = messageReadMapper.selectImMessageReadList(
            new ImMessageRead() {{ setMessageId(messageId); }}
        );

        List<Long> readUserIds = readRecords.stream()
            .map(ImMessageRead::getUserId)
            .collect(Collectors.toList());

        detail.setReadCount(readUserIds.size());
        detail.setUnreadCount(members.size() - readUserIds.size());

        // 批量加载所有相关用户信息（消除 N+1 查询）
        Set<Long> readUserIdSet = new HashSet<>(readUserIds);
        List<Long> allUserIds = members.stream()
                .map(ImConversationMember::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = userMapper.selectImUserListByIds(allUserIds).stream()
                .collect(Collectors.toMap(SysUser::getUserId, u -> u, (a, b) -> a));

        // 构建已读用户列表
        List<ImMessageReadDetailVO.ReadUserInfo> readUsers = new ArrayList<>();
        for (ImMessageRead read : readRecords) {
            SysUser user = userMap.get(read.getUserId());
            if (user != null) {
                ImMessageReadDetailVO.ReadUserInfo userInfo = new ImMessageReadDetailVO.ReadUserInfo();
                userInfo.setUserId(user.getUserId());
                userInfo.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());
                userInfo.setAvatar(user.getAvatar());
                userInfo.setReadTime(read.getReadTime());
                readUsers.add(userInfo);
            }
        }
        detail.setReadUsers(readUsers);

        // 构建未读用户列表
        List<ImMessageReadDetailVO.UnreadUserInfo> unreadUsers = new ArrayList<>();
        for (ImConversationMember member : members) {
            if (!readUserIdSet.contains(member.getUserId())) {
                SysUser user = userMap.get(member.getUserId());
                if (user != null) {
                    ImMessageReadDetailVO.UnreadUserInfo userInfo = new ImMessageReadDetailVO.UnreadUserInfo();
                    userInfo.setUserId(user.getUserId());
                    userInfo.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());
                    userInfo.setAvatar(user.getAvatar());
                    unreadUsers.add(userInfo);
                }
            }
        }
        detail.setUnreadUsers(unreadUsers);

        return detail;
    }

    @Override
    public List<ImMessageReadStatusVO> getConversationMessageReadStatus(Long conversationId, Long userId) {
        // 验证用户是否是该会话的成员
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            throw new BusinessException("用户不是会话成员");
        }

        // 获取会话中当前用户发送的消息
        List<ImMessage> messages = messageMapper.selectList(
            new LambdaQueryWrapper<ImMessage>()
                .eq(ImMessage::getConversationId, conversationId)
                .eq(ImMessage::getSenderId, userId)
                .orderByDesc(ImMessage::getCreateTime)
                .last("100") // 只返回最近100条
        );

        // 批量加载所有消息的已读记录（1次查询替代N次）
        List<Long> messageIds = messages.stream().map(ImMessage::getId).collect(Collectors.toList());
        List<Map<String, Object>> readCounts = messageReadMapper.batchCountReadUsersByMessageIds(messageIds);
        Map<Long, Integer> readCountMap = new HashMap<>();
        for (Map<String, Object> row : readCounts) {
            readCountMap.put(((Number) row.get("message_id")).longValue(), ((Number) row.get("read_count")).intValue());
        }

        // 获取会话成员总数
        ImConversation conversation = conversationMapper.selectById(conversationId);
        int totalCount = 2;
        if (conversation != null && CONVERSATION_TYPE_GROUP.equals(conversation.getType())) {
            List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(conversationId);
            totalCount = members.size();
        }

        List<ImMessageReadStatusVO> statusList = new ArrayList<>();
        for (ImMessage message : messages) {
            ImMessageReadStatusVO status = new ImMessageReadStatusVO();
            status.setMessageId(message.getId());
            status.setConversationId(conversationId);
            status.setTotalCount(totalCount);
            status.setReadCount(readCountMap.getOrDefault(message.getId(), 0));
            status.setUnreadCount(totalCount - status.getReadCount());
            status.setCanViewReadStatus(true);
            statusList.add(status);
        }

        return statusList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revokeReadReceipt(Long messageId, Long userId) {
        ImMessageRead existing = messageReadMapper.selectByMessageIdAndUserId(messageId, userId);
        if (existing != null) {
            messageReadMapper.deleteImMessageReadById(existing.getId());
            log.debug("撤回已读回执: messageId={}, userId={}", messageId, userId);
        }
    }

    /**
     * 广播已读状态给发送者
     */
    private void broadcastReadStatus(Long messageId, Long readerUserId, Long senderId) {
        try {
            Map<Long, jakarta.websocket.Session> onlineUsers = ImWebSocketEndpoint.getOnlineUsers();
            jakarta.websocket.Session senderSession = onlineUsers.get(senderId);

            if (senderSession != null && senderSession.isOpen()) {
                // 获取读者信息
                SysUser reader = userMapper.selectImUserById(readerUserId);
                String readerName = reader != null ?
                    (reader.getNickName() != null ? reader.getNickName() : reader.getUserName()) : "未知用户";

                Map<String, Object> readNotification = new HashMap<>();
                readNotification.put("type", "read");
                readNotification.put("messageId", messageId);
                readNotification.put("userId", readerUserId);
                readNotification.put("userName", readerName);
                readNotification.put("timestamp", LocalDateTime.now().toString());

                String json = OBJECT_MAPPER.writeValueAsString(readNotification);
                senderSession.getBasicRemote().sendText(json);

                log.debug("已广播已读状态: messageId={}, readerId={}, senderId={}", messageId, readerUserId, senderId);
            }
        } catch (Exception e) {
            log.error("广播已读状态失败: messageId={}, readerId={}", messageId, readerUserId, e);
        }
    }

    /**
     * 获取需要标记为已读的消息列表
     */
    private List<ImMessage> getMessagesToMarkAsRead(Long conversationId, Long userId, Long upToMessageId) {
        // 获取用户最后已读消息ID
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        Long lastReadMessageId = member != null ? member.getLastReadMessageId() : null;

        // 查询需要标记的消息
        LambdaQueryWrapper<ImMessage> queryWrapper = new LambdaQueryWrapper<ImMessage>()
            .eq(ImMessage::getConversationId, conversationId)
            .ne(ImMessage::getSenderId, userId); // 排除自己发送的消息

        if (lastReadMessageId != null) {
            queryWrapper.gt(ImMessage::getId, lastReadMessageId);
        }

        if (upToMessageId != null) {
            queryWrapper.le(ImMessage::getId, upToMessageId);
        }

        queryWrapper.orderByAsc(ImMessage::getId);

        return messageMapper.selectList(queryWrapper);
    }
}
