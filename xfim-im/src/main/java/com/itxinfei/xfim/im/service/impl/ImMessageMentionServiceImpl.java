package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.domain.ImMessageMention;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.mention.ImMentionInfo;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMentionMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImMessageMentionService;

import static com.itxinfei.xfim.im.constant.SystemConstants.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 消息@提及服务实现
 *
 * @author itxinfei
 */
@Service
public class ImMessageMentionServiceImpl implements ImMessageMentionService {

    private static final tools.jackson.databind.ObjectMapper OBJECT_MAPPER = new tools.jackson.databind.ObjectMapper();

    private static final Logger log = LoggerFactory.getLogger(ImMessageMentionServiceImpl.class);

    /** 匹配@所有人/@all */
    private static final Pattern MENTION_ALL_PATTERN = Pattern.compile("@所有人|@all");
    /** 匹配@{userId:name}或@userId格式 */
    private static final Pattern MENTION_USER_PATTERN = Pattern.compile("\\@\\{(\\d+):[^}]+\\}|@(\\d+)");

    @Autowired
    private ImMessageMentionMapper mentionMapper;

    @Autowired
    private ImConversationMapper conversationMapper;

    @Autowired
    private ImGroupMemberMapper groupMemberMapper;

    @Autowired
    private ImConversationMemberMapper conversationMemberMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Autowired
    private ImMessageMapper messageMapper;

    @Autowired
    private com.itxinfei.xfim.im.util.MessageEncryptionUtil mentionEncryptionUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createMentions(Long messageId, ImMentionInfo mentionInfo, Long senderId) {
        if (mentionInfo == null) {
            return;
        }

        List<Long> mentionedUserIds = new ArrayList<>();

        // 处理@所有人的情况
        if (Boolean.TRUE.equals(mentionInfo.getMentionAll())) {
            // 验证权限：只有群主和管理员可以使用@所有人
            if (mentionInfo.getConversationId() != null) {
                validateMentionAllPermission(mentionInfo.getConversationId(), senderId);
            }

            // 获取群组所有成员并创建提及记录
            List<Long> allMemberIds = getAllGroupMemberIds(mentionInfo.getConversationId());
            if (allMemberIds != null && !allMemberIds.isEmpty()) {
                for (Long memberId : allMemberIds) {
                    // 不@发送者自己
                    if (!memberId.equals(senderId)) {
                        ImMessageMention mention = new ImMessageMention();
                        mention.setMessageId(messageId);
                        mention.setMentionedUserId(memberId);
                        mention.setMentionedBy(senderId);
                        mention.setMentionType("ALL");
                        mention.setIsRead(0);
                        mention.setCreateTime(LocalDateTime.now());
                        mentionMapper.insert(mention);
                        mentionedUserIds.add(memberId);
                    }
                }
            } else {
                // 如果无法获取群成员列表，创建一条@所有人的记录作为标记
                ImMessageMention mention = new ImMessageMention();
                mention.setMessageId(messageId);
                mention.setMentionedUserId(-1L); // -1表示@所有人
                mention.setMentionedBy(senderId);
                mention.setMentionType("ALL");
                mention.setIsRead(0);
                mention.setCreateTime(LocalDateTime.now());
                mentionMapper.insert(mention);
            }
        }

        // 处理@特定用户的情况
        if (mentionInfo.getUserIds() != null && !mentionInfo.getUserIds().isEmpty()) {
            for (Long userId : mentionInfo.getUserIds()) {
                // 不@自己
                if (!userId.equals(senderId)) {
                    ImMessageMention mention = new ImMessageMention();
                    mention.setMessageId(messageId);
                    mention.setMentionedUserId(userId);
                    mention.setMentionedBy(senderId);
                    mention.setMentionType(MENTION_TYPE_USER);
                    mention.setIsRead(0);
                    mention.setCreateTime(LocalDateTime.now());

                    mentionMapper.insert(mention);
                    mentionedUserIds.add(userId);
                }
            }
        }

        // 通过WebSocket通知被@的用户
        if (!mentionedUserIds.isEmpty()) {
            broadcastMentionNotification(messageId, mentionedUserIds, senderId, mentionInfo.getConversationId());
        }
    }

    /**
     * 验证用户是否有权限使用@所有人
     * 只有群主和管理员可以使用@所有人
     *
     * @param conversationId 会话ID
     * @param senderId 发送者ID
     */
    private void validateMentionAllPermission(Long conversationId, Long senderId) {
        ImConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            return; // 会话不存在，不验证
        }

        // 只对群聊进行权限验证
        if (CONVERSATION_TYPE_GROUP.equals(conversation.getType())) {
            Long groupId = conversation.getTargetId();
            ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, senderId);

            if (member == null) {
                throw new BusinessException("您不是该群组成员");
            }

            String role = member.getRole();
            if (!ROLE_OWNER.equals(role) && !ROLE_ADMIN.equals(role)) {
                throw new BusinessException("只有群主和管理员可以使用@所有人");
            }
        }
    }

    /**
     * 获取群组所有成员ID
     *
     * @param conversationId 会话ID
     * @return 成员ID列表
     */
    private List<Long> getAllGroupMemberIds(Long conversationId) {
        ImConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null || !"GROUP".equals(conversation.getType())) {
            return null;
        }

        Long groupId = conversation.getTargetId();
        List<ImGroupMember> members = groupMemberMapper.selectImGroupMemberListByGroupId(groupId);

        return members.stream()
                .map(ImGroupMember::getUserId)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<ImMessageMention> getUnreadMentions(Long userId) {
        return mentionMapper.selectUnreadMentions(userId);
    }

    @Override
    public int getUnreadMentionCount(Long userId) {
        return mentionMapper.countUnreadMentions(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long messageId, Long userId) {
        mentionMapper.markAsRead(messageId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchMarkAsRead(List<Long> mentionIds, Long userId) {
        if (mentionIds != null && !mentionIds.isEmpty()) {
            // 只更新属于当前用户的提及记录，避免顺手把别人的@标成已读
            mentionMapper.batchMarkAsReadOwned(mentionIds, userId);
        }
    }

    @Override
    public List<com.itxinfei.xfim.im.vo.mention.ImMentionItemVO> getUnreadMentionItems(Long userId, int limit) {
        int size = Math.min(Math.max(limit, 1), 100);
        List<com.itxinfei.xfim.im.vo.mention.ImMentionItemVO> items = mentionMapper.selectUnreadMentionItems(userId, size);
        if (items == null || items.isEmpty()) {
            return items == null ? new ArrayList<>() : items;
        }
        for (com.itxinfei.xfim.im.vo.mention.ImMentionItemVO item : items) {
            if (item.getIsRevoked() != null && item.getIsRevoked() == 1) {
                item.setContent("[消息已撤回]");
            } else {
                item.setContent(summarizeContent(item.getContent()));
            }
            // 私聊会话的 name 是空的，列表里显示成「会话」没法分辨是谁，用对方昵称兜底
            if ("PRIVATE".equals(item.getConversationType())
                    && (item.getConversationName() == null || item.getConversationName().isBlank())
                    && item.getConversationId() != null) {
                item.setConversationName(resolvePrivatePeerName(item.getConversationId(), userId));
            }
        }
        return items;
    }

    /**
     * 私聊会话的对端昵称：从成员表里找一个不等于当前用户的活跃成员
     */
    private String resolvePrivatePeerName(Long conversationId, Long selfId) {
        List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(conversationId);
        if (members == null || members.isEmpty()) {
            return null;
        }
        for (ImConversationMember member : members) {
            if (member.getUserId() == null || member.getUserId().equals(selfId)) {
                continue;
            }
            if (member.getIsDeleted() != null && member.getIsDeleted() == 1) {
                continue;
            }
            SysUser user = userMapper.selectImUserById(member.getUserId());
            if (user != null) {
                String nick = user.getNickName();
                return (nick == null || nick.isBlank()) ? user.getUserName() : nick;
            }
            if (member.getNickname() != null && !member.getNickname().isBlank()) {
                return member.getNickname();
            }
        }
        return null;
    }

    /**
     * 提及消息正文摘要：库里是密文，先解密再截断，避免「@我」列表直接暴露乱码或整段长文
     */
    private String summarizeContent(String storedContent) {
        if (storedContent == null || storedContent.isEmpty()) {
            return "";
        }
        String plain;
        try {
            plain = mentionEncryptionUtil.decryptMessage(storedContent);
        } catch (Exception e) {
            log.warn("提及消息解密失败，按原文返回", e);
            plain = storedContent;
        }
        if (plain == null) {
            return "";
        }
        // 库里存的是 @{userId:昵称} 原文，列表里直接显示 @昵称 更好读
        plain = plain.replaceAll("@\\{(\\d+):([^}]+)\\}", "@$2");
        return plain.length() > 120 ? plain.substring(0, 120) + "…" : plain;
    }

    @Override
    public ImMentionInfo parseMentions(String content) {
        ImMentionInfo mentionInfo = new ImMentionInfo();
        List<Long> userIds = new ArrayList<>();

        if (content == null || content.isEmpty()) {
            return mentionInfo;
        }

        // 检测@所有人
        Matcher mentionAllMatcher = MENTION_ALL_PATTERN.matcher(content);
        if (mentionAllMatcher.find()) {
            mentionInfo.setMentionAll(true);
            mentionInfo.setMentionAllType("ALL");
        }

        // 检测@用户（格式：@{userId:用户名} 或 @userId）
        Matcher mentionUserMatcher = MENTION_USER_PATTERN.matcher(content);

        while (mentionUserMatcher.find()) {
            String userIdStr = mentionUserMatcher.group(1) != null ? mentionUserMatcher.group(1) : mentionUserMatcher.group(2);
            try {
                Long userId = Long.parseLong(userIdStr);
                if (!userIds.contains(userId)) {
                    userIds.add(userId);
                }
            } catch (NumberFormatException e) {
                // 忽略无效的用户ID
            }
        }

        mentionInfo.setUserIds(userIds);
        return mentionInfo;
    }

    /**
     * 获取会话中可以@的用户列表
     *
     * @param conversationId 会话ID
     * @param keyword         搜索关键词
     * @return 可@的用户列表
     */
    public List<Map<String, Object>> getMentionableUsers(Long conversationId, String keyword) {
        List<Map<String, Object>> users = new ArrayList<>();

        ImConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            return users;
        }

        // 获取会话成员
        List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(conversationId);

        // 批量加载用户信息
        List<Long> userIds = members.stream().map(ImConversationMember::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> userList = userMapper.selectImUserListByIds(userIds);
            for (SysUser u : userList) {
                userMap.put(u.getUserId(), u);
            }
        }

        for (ImConversationMember member : members) {
            SysUser user = userMap.get(member.getUserId());
            // RuoYi 的 status：0=正常，1=停用；之前写反了，正常用户全被过滤掉，群 @ 列表永远为空
            if (user == null || "1".equals(user.getStatus())) {
                continue;
            }

            if (keyword != null && !keyword.isEmpty()) {
                String name = user.getNickName() != null ? user.getNickName() : user.getUserName();
                if (!name.toLowerCase().contains(keyword.toLowerCase())) {
                    continue;
                }
            }

            Map<String, Object> userInfo = new java.util.HashMap<>();
            userInfo.put("userId", user.getUserId());
            userInfo.put("userName", user.getUserName());
            userInfo.put("nickname", user.getNickName());
            userInfo.put("avatar", user.getAvatar());
            userInfo.put("displayName", user.getNickName() != null ? user.getNickName() : user.getUserName());

            users.add(userInfo);
        }

        return users;
    }

    /**
     * 检查用户是否可以被@所有人
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     * @return 是否可以@所有人
     */
    public boolean canMentionAll(Long conversationId, Long userId) {
        try {
            validateMentionAllPermission(conversationId, userId);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    /**
     * 广播@提及通知给被@的用户
     *
     * @param messageId        消息ID
     * @param mentionedUserIds 被@的用户ID列表
     * @param senderId         发送者ID
     * @param conversationId    会话ID
     */
    private void broadcastMentionNotification(Long messageId, List<Long> mentionedUserIds,
                                               Long senderId, Long conversationId) {
        try {
            // 获取发送者信息
            SysUser sender = userMapper.selectImUserById(senderId);
            String senderName = sender != null ?
                (sender.getNickName() != null ? sender.getNickName() : sender.getUserName()) : "未知用户";

            // 获取消息信息
            ImMessage message = messageMapper.selectImMessageById(messageId);

            // 构建通知数据
            Map<String, Object> notification = new java.util.HashMap<>();
            notification.put("type", "mention");
            notification.put("messageId", messageId);
            notification.put("conversationId", conversationId);
            notification.put("senderId", senderId);
            notification.put("senderName", senderName);
            notification.put("timestamp", LocalDateTime.now().toString());

            if (message != null) {
                notification.put("messageType", message.getMessageType());
                notification.put("messagePreview", getMessagePreview(message.getContent()));
            }

            String messageJson = OBJECT_MAPPER.writeValueAsString(notification);

            // 获取在线用户
            Map<Long, jakarta.websocket.Session> onlineUsers =
                com.itxinfei.xfim.im.websocket.ImWebSocketEndpoint.getOnlineUsers();

            // 向被@的在线用户发送通知
            for (Long mentionedUserId : mentionedUserIds) {
                jakarta.websocket.Session targetSession = onlineUsers.get(mentionedUserId);
                if (targetSession != null && targetSession.isOpen()) {
                    try {
                        targetSession.getBasicRemote().sendText(messageJson);
                        log.info("已发送@提及通知: messageId={}, mentionedUserId={}", messageId, mentionedUserId);
                    } catch (Exception e) {
                        log.error("发送@提及通知失败: userId={}", mentionedUserId, e);
                    }
                }
            }

        } catch (Exception e) {
            log.error("广播@提及通知失败: messageId={}", messageId, e);
        }
    }

    /**
     * 获取消息预览
     *
     * @param content 消息内容
     * @return 预览文本
     */
    private String getMessagePreview(String content) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        // 如果是加密内容，尝试解密
        if (content.length() > 50) {
            return content.substring(0, 50) + "...";
        }
        return content;
    }
}
