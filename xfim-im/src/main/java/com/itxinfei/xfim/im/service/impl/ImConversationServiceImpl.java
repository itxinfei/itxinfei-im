package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.constant.ImErrorCode;
import com.itxinfei.xfim.im.constant.MessageStatusConstants;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.*;
import com.itxinfei.xfim.im.dto.conversation.ImConversationCreateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImConversationUpdateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImGroupConversationCreateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImPrivateConversationCreateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMarkerMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMentionMapper;
import com.itxinfei.xfim.im.mapper.ImUserSessionMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImConversationService;
import com.itxinfei.xfim.im.util.BeanCopyUtil;
import com.itxinfei.xfim.im.util.ImRedisUtil;
import com.itxinfei.xfim.im.vo.conversation.ImConversationVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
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
 * 会话服务实现
 *
 * @author itxinfei
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImConversationServiceImpl implements ImConversationService {

    private static final Logger log = LoggerFactory.getLogger(ImConversationServiceImpl.class);

    private static final String CONVERSATION_TYPE_PRIVATE = MessageStatusConstants.CONVERSATION_TYPE_PRIVATE;
    private static final String CONVERSATION_TYPE_SINGLE = "SINGLE";
    private static final String CONVERSATION_TYPE_GROUP = MessageStatusConstants.CONVERSATION_TYPE_GROUP;
    private static final String MARKER_TYPE_CONV_PIN = "CONV_PIN";
    private static final String DEFAULT_GROUP_AVATAR = "/images/group-avatar.png";
    private static final String CACHE_KEY_PREFIX_CONVERSATION_LIST = SystemConstants.CACHE_KEY_CONVERSATION_LIST;
    private static final int CONVERSATION_LIST_CACHE_TTL_MINUTES = 5;
    private static final String ROLE_OWNER = "OWNER";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_MEMBER = "MEMBER";

    private final ImConversationMapper imConversationMapper;
    private final ImConversationMemberMapper imConversationMemberMapper;
    private final ImGroupMemberMapper imGroupMemberMapper;
    private final ImUserSessionMapper imUserSessionMapper;
    private final ImSysUserMapper imUserMapper;
    private final ImMessageMapper imMessageMapper;
    private final ImMessageMentionMapper imMessageMentionMapper;
    private final ImMessageMarkerMapper imMessageMarkerMapper;
    private final ImRedisUtil imRedisUtil;
    private final ImGroupMapper imGroupMapper;
    private final com.itxinfei.xfim.im.util.MessageEncryptionUtil encryptionUtil;
    private final com.itxinfei.xfim.im.util.ImDistributedLock distributedLock;
    private final com.itxinfei.xfim.im.service.ImGroupService imGroupService;

    /**
     * 构造器注入依赖
     */
    public ImConversationServiceImpl(ImConversationMapper imConversationMapper,
            ImConversationMemberMapper imConversationMemberMapper,
            ImGroupMemberMapper imGroupMemberMapper,
            ImUserSessionMapper imUserSessionMapper,
            ImSysUserMapper imUserMapper,
            ImMessageMapper imMessageMapper,
            ImMessageMentionMapper imMessageMentionMapper,
            ImMessageMarkerMapper imMessageMarkerMapper,
            ImRedisUtil imRedisUtil,
            ImGroupMapper imGroupMapper,
            com.itxinfei.xfim.im.util.MessageEncryptionUtil encryptionUtil,
            com.itxinfei.xfim.im.util.ImDistributedLock distributedLock,
            com.itxinfei.xfim.im.service.ImGroupService imGroupService) {
        this.imConversationMapper = imConversationMapper;
        this.imConversationMemberMapper = imConversationMemberMapper;
        this.imGroupMemberMapper = imGroupMemberMapper;
        this.imUserSessionMapper = imUserSessionMapper;
        this.imUserMapper = imUserMapper;
        this.imMessageMapper = imMessageMapper;
        this.imMessageMentionMapper = imMessageMentionMapper;
        this.imMessageMarkerMapper = imMessageMarkerMapper;
        this.imRedisUtil = imRedisUtil;
        this.imGroupMapper = imGroupMapper;
        this.encryptionUtil = encryptionUtil;
        this.distributedLock = distributedLock;
        this.imGroupService = imGroupService;
    }

    @Override
    public List<ImConversationVO> getUserConversations(Long userId) {
        return getUserConversationsOptimized(userId);
    }

    @Override
    public List<ImConversationVO> getUserConversations(Long userId, String filter) {
        // 先获取全部会话
        List<ImConversationVO> allConversations = getUserConversationsOptimized(userId);

        // 根据筛选条件过滤
        if (filter == null || SystemConstants.CONVERSATION_FILTER_ALL.equalsIgnoreCase(filter)) {
            return allConversations;
        }

        List<ImConversationVO> filteredList = new java.util.ArrayList<>();
        for (ImConversationVO vo : allConversations) {
            boolean match = false;
            switch (filter.toLowerCase()) {
                case "unread":
                    match = vo.getUnreadCount() != null && vo.getUnreadCount() > 0;
                    break;
                case "pinned":
                    match = Boolean.TRUE.equals(vo.getIsPinned());
                    break;
                case "muted":
                    match = Boolean.TRUE.equals(vo.getIsMuted());
                    break;
                case "mention":
                case "@me":
                    match = Boolean.TRUE.equals(vo.getHasMention());
                    break;
                case "group":
                    match = CONVERSATION_TYPE_GROUP.equalsIgnoreCase(vo.getType());
                    break;
                case "file":
                    // 文件筛选：最后消息类型包含文件、图片、视频、语音
                    String type = vo.getLastMessageType();
                    match = "FILE".equalsIgnoreCase(type) || "IMAGE".equalsIgnoreCase(type)
                            || "VIDEO".equalsIgnoreCase(type) || "VOICE".equalsIgnoreCase(type);
                    break;
                default:
                    match = true;
                    break;
            }
            if (match) {
                filteredList.add(vo);
            }
        }
        return filteredList;
    }

    /**
     * 优化版本的会话列表查询 - 使用批量查询避免N+1问题
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    private List<ImConversationVO> getUserConversationsOptimized(Long userId) {
        String cacheKey = SystemConstants.CACHE_KEY_CONVERSATION_LIST + userId;

        // 尝试从缓存获取
        @SuppressWarnings("unchecked")
        List<ImConversationVO> cachedList = (List<ImConversationVO>) imRedisUtil.get(cacheKey);
        if (cachedList != null) {
            return cachedList;
        }

        // 批量查询：一次性获取会话和成员信息
        List<ImConversationVO> conversations = imConversationMapper.selectUserConversationsWithMembers(userId);
        if (conversations == null || conversations.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 收集所有需要批量查询的ID
        java.util.Set<Long> conversationIds = new java.util.HashSet<>();
        java.util.Set<Long> userIds = new java.util.HashSet<>();
        java.util.Set<Long> groupIds = new java.util.HashSet<>();

        for (ImConversationVO vo : conversations) {
            conversationIds.add(vo.getId());
            if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(vo.getType()) || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(vo.getType())) {
                Long peerUserId = getPeerUserId(vo.getId(), userId);
                if (peerUserId != null) {
                    userIds.add(peerUserId);
                }
            } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(vo.getType())) {
                if (vo.getTargetId() != null) {
                    groupIds.add(vo.getTargetId());
                }
            }
        }

        // 批量查询：一次性获取所有需要的数据（3个查询替代N个查询）
        java.util.Map<Long, ImMessage> lastMessageMap = new java.util.HashMap<>();
        if (!conversationIds.isEmpty()) {
            List<ImMessage> lastMessages = imMessageMapper
                    .selectLastMessagesByConversationIds(new java.util.ArrayList<>(conversationIds));
            for (ImMessage msg : lastMessages) {
                lastMessageMap.put(msg.getConversationId(), msg);
            }
        }

        java.util.Map<Long, SysUser> userMap = new java.util.HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = imUserMapper.selectImUserListByIds(new java.util.ArrayList<>(userIds));
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        java.util.Map<Long, ImGroup> groupMap = new java.util.HashMap<>();
        if (!groupIds.isEmpty()) {
            List<ImGroup> groups = imGroupMapper.selectGroupsByIds(new java.util.ArrayList<>(groupIds));
            for (ImGroup group : groups) {
                groupMap.put(group.getId(), group);
            }
        }

        // conversation_id 唯一映射：GROUP 会话优先按会话ID找群，target_id 只作兜底（历史数据 target_id 有重复）
        java.util.Map<Long, ImGroup> groupByConvId = new java.util.HashMap<>();
        if (!conversationIds.isEmpty()) {
            List<ImGroup> convGroups = imGroupMapper.selectGroupsByConversationIds(new java.util.ArrayList<>(conversationIds));
            for (ImGroup group : convGroups) {
                if (group.getConversationId() != null) {
                    groupByConvId.put(group.getConversationId(), group);
                }
            }
        }

        // 批量查询：获取用户所有未读的 @ 提及会话ID
        List<Long> unreadMentionConvIds = imMessageMentionMapper.selectUnreadMentionConversationIds(userId);
        if (unreadMentionConvIds == null) {
            unreadMentionConvIds = new java.util.ArrayList<>();
        }

        // 批量查询：获取当前用户的所有会话状态（置顶、免打扰、草稿等）
        List<ImUserSession> userSessions = imUserSessionMapper.selectByUserId(userId);
        java.util.Map<Long, ImUserSession> sessionMap = new java.util.HashMap<>();
        if (userSessions != null) {
            for (ImUserSession session : userSessions) {
                sessionMap.put(session.getConversationId(), session);
            }
        }

        // 批量查询：获取所有会话的置顶消息（PIN）标记
        java.util.List<ImMessageMarker> pinMarkers = imMessageMarkerMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImMessageMarker>()
                        .eq(ImMessageMarker::getMarkerType, MARKER_TYPE_CONV_PIN)
                        .in(ImMessageMarker::getConversationId, conversationIds)
        );
        java.util.Map<Long, Long> convPinnedMsgIdMap = new java.util.HashMap<>();
        java.util.Set<Long> pinnedMessageIds = new java.util.HashSet<>();
        if (pinMarkers != null) {
            for (ImMessageMarker marker : pinMarkers) {
                convPinnedMsgIdMap.put(marker.getConversationId(), marker.getMessageId());
                pinnedMessageIds.add(marker.getMessageId());
            }
        }

        // 批量查询：获取置顶消息的具体内容
        java.util.Map<Long, ImMessage> pinnedMessageMap = new java.util.HashMap<>();
        if (!pinnedMessageIds.isEmpty()) {
            List<ImMessage> pinnedMessages = imMessageMapper.selectBatchIds(new java.util.ArrayList<>(pinnedMessageIds));
            for (ImMessage msg : pinnedMessages) {
                pinnedMessageMap.put(msg.getId(), msg);
            }
        }

        // 组装VO数据
        List<ImConversationVO> voList = new ArrayList<>();
        java.util.Map<Long, ImConversationVO> privateConversationMap = new java.util.HashMap<>();

        for (ImConversationVO vo : conversations) {
            // 设置是否有未读 @ 提及
            vo.setHasMention(unreadMentionConvIds.contains(vo.getId()));

            // 设置草稿内容
            ImUserSession session = sessionMap.get(vo.getId());
            if (session != null) {
                vo.setDraft(session.getDraftContent());
                // 同时同步下置顶和免打扰状态，确保以 user_session 表为准
                vo.setIsPinned(session.getIsPinned());
                vo.setIsMuted(session.getIsMuted());
            }

            // 设置置顶消息（PIN）
            Long pinnedMsgId = convPinnedMsgIdMap.get(vo.getId());
            if (pinnedMsgId != null) {
                ImMessage pinnedMsg = pinnedMessageMap.get(pinnedMsgId);
                if (pinnedMsg != null) {
                    com.itxinfei.xfim.im.vo.message.ImMessageVO pinnedVO = new com.itxinfei.xfim.im.vo.message.ImMessageVO();
                    BeanUtils.copyProperties(pinnedMsg, pinnedVO);
                    pinnedVO.setSendTime(pinnedMsg.getCreateTime());
                    // 解密
                    pinnedVO.setContent(encryptionUtil.decryptMessage(pinnedMsg.getContent()));
                    vo.setPinnedMessage(pinnedVO);
                }
            }

            // 设置最后消息
            ImMessage lastMessage = lastMessageMap.get(vo.getId());
            if (lastMessage != null) {
                com.itxinfei.xfim.im.vo.message.ImMessageVO messageVO = new com.itxinfei.xfim.im.vo.message.ImMessageVO();
                BeanUtils.copyProperties(lastMessage, messageVO);
                messageVO.setSendTime(lastMessage.getCreateTime());
                // 解密消息内容
                if (lastMessage.getContent() != null) {
                    try {
                        messageVO.setContent(encryptionUtil.decryptMessage(lastMessage.getContent()));
                    } catch (Exception e) {
                        log.warn("消息解密失败: messageId={}", lastMessage.getId(), e);
                        messageVO.setContent("[加密消息]");
                    }
                }
                vo.setLastMessage(messageVO);
                vo.setLastMessageTime(lastMessage.getCreateTime());
                // 设置最后消息类型
                vo.setLastMessageType(lastMessage.getMessageType());
            }

            // 设置会话相关信息
            if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(vo.getType()) || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(vo.getType())) {
                // 私聊会话，从Map中获取对方用户信息（已批量查询）
                Long peerUserId = getPeerUserId(vo.getId(), userId);
                if (peerUserId != null) {
                    SysUser peerUser = userMap.get(peerUserId);
                    if (peerUser != null) {
                        String peerName = peerUser.getNickName() != null ? peerUser.getNickName()
                                : peerUser.getUserName();
                        String peerAvatar = peerUser.getAvatar();
                        vo.setPeerName(peerName);
                        vo.setPeerAvatar(peerAvatar);
                        vo.setName(peerName);
                        vo.setAvatar(peerAvatar);
                        // 修复：targetId 应该是对方用户的 ID，而不是两个用户 ID 中较小的那个
                        vo.setTargetId(peerUserId);
                        // 新增：peerUserId 字段，方便前端直接使用
                        vo.setPeerUserId(peerUserId);

                        // 私聊会话去重
                        ImConversationVO existing = privateConversationMap.get(peerUserId);
                        if (existing == null) {
                            privateConversationMap.put(peerUserId, vo);
                        } else {
                            // 比较最后消息时间，保留较新的
                            if (vo.getLastMessageTime() != null &&
                                    (existing.getLastMessageTime() == null ||
                                            vo.getLastMessageTime().isAfter(existing.getLastMessageTime()))) {
                                privateConversationMap.put(peerUserId, vo);
                            }
                        }
                    }
                }
            } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(vo.getType())) {
                // 群聊会话：先按 conversation_id 精确定位群，取不到再退回 target_id
                ImGroup group = groupByConvId.get(vo.getId());
                if (group == null && vo.getTargetId() != null) {
                    group = groupMap.get(vo.getTargetId());
                }
                if (group != null) {
                    String groupName = group.getName();
                    if (groupName == null || groupName.isEmpty()) {
                        groupName = vo.getName() != null ? vo.getName() : "群聊";
                    }
                    String groupAvatar = group.getAvatar();
                    if (groupAvatar == null || groupAvatar.isEmpty()) {
                        groupAvatar = DEFAULT_GROUP_AVATAR;
                    }
                    vo.setPeerName(groupName);
                    vo.setPeerAvatar(groupAvatar);
                    vo.setName(groupName);
                    vo.setAvatar(groupAvatar);
                } else {
                    // 群组信息获取失败，使用会话自身名称
                    String groupName = vo.getName();
                    if (groupName == null || groupName.isEmpty()) {
                        groupName = "群聊";
                    }
                    vo.setPeerName(groupName);
                    vo.setPeerAvatar(DEFAULT_GROUP_AVATAR);
                    vo.setName(groupName);
                    vo.setAvatar(DEFAULT_GROUP_AVATAR);
                }
                // 群聊会话直接添加到结果列表
                voList.add(vo);
            }
        }

        // 将去重后的私聊会话添加到结果列表
        voList.addAll(privateConversationMap.values());

        // 按最后更新时间排序
        voList.sort((a, b) -> {
            if (a.getLastMessageTime() != null && b.getLastMessageTime() != null) {
                return b.getLastMessageTime().compareTo(a.getLastMessageTime());
            }
            return b.getUpdateTime().compareTo(a.getUpdateTime());
        });

        // 存入缓存，过期时间5分钟
        imRedisUtil.set(cacheKey, voList, CONVERSATION_LIST_CACHE_TTL_MINUTES, java.util.concurrent.TimeUnit.MINUTES);

        return voList;
    }

    private void clearConversationListCache(Long userId) {
        String cacheKey = CACHE_KEY_PREFIX_CONVERSATION_LIST + userId;
        imRedisUtil.delete(cacheKey);
    }

    /**
     * 清除会话所有成员的会话列表缓存（置顶/免打扰等全局变更时使用）
     */
    private void clearAllMembersCache(Long conversationId) {
        List<com.itxinfei.xfim.im.domain.ImConversationMember> members =
                imConversationMemberMapper.selectByConversationId(conversationId);
        if (members != null) {
            for (com.itxinfei.xfim.im.domain.ImConversationMember member : members) {
                if (member != null && member.getUserId() != null) {
                    clearConversationListCache(member.getUserId());
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversation(Long userId, Long conversationId) {
        assertConversationAccess(conversationId, userId);

        // 迁移期双写：成员关系表 + 用户会话状态表都标记删除
        imConversationMemberMapper.markAsDeleted(conversationId, userId);
        imUserSessionMapper.markDeleted(userId, conversationId);

        // 清除缓存
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pinConversation(Long userId, Long conversationId, Boolean isPinned) {
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);

        imUserSessionMapper.updatePinned(userId, conversationId, isPinned ? 1 : 0);
        // 迁移期回写旧表，避免历史路径读到脏数据
        imConversationMemberMapper.updatePinned(conversationId, userId, isPinned ? 1 : 0);

        // 清除缓存
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void muteConversation(Long userId, Long conversationId, Boolean isMuted) {
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);

        imUserSessionMapper.updateMuted(userId, conversationId, isMuted ? 1 : 0);
        // 迁移期回写旧表，避免历史路径读到脏数据
        imConversationMemberMapper.updateMuted(conversationId, userId, isMuted ? 1 : 0);

        // 清除缓存
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long userId, Long conversationId) {
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);

        // 将未读消息数设为0（新表 + 旧表）
        imUserSessionMapper.updateUnreadCount(userId, conversationId, 0);
        imConversationMemberMapper.updateUnreadCount(conversationId, userId, 0);

        // 获取会话最后一条消息ID作为最后已读消息ID
        com.itxinfei.xfim.im.domain.ImMessage lastMessage = imMessageMapper.selectLastMessageByConversationId(conversationId);
        if (lastMessage != null) {
            imUserSessionMapper.updateLastReadMessage(userId, conversationId, lastMessage.getId());
            imConversationMemberMapper.updateLastReadMessageId(conversationId, userId, lastMessage.getId());
        }

        // 同时标记会话中的所有针对该用户的@提及为已读
        imMessageMentionMapper.markAsReadByConversation(conversationId, userId);

        // 清除缓存
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsUnread(Long userId, Long conversationId) {
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);
        // 只把标记写回 1 条：不伪造具体消息，也不回退 lastReadMessageId，
        // 用户打开会话后仍由正常已读链路清掉
        imUserSessionMapper.updateUnreadCount(userId, conversationId, 1);
        imConversationMemberMapper.updateUnreadCount(conversationId, userId, 1);
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(Long userId, Long conversationId, String draftContent) {
        // 草稿存在 im_user_session，行不存在时那条 UPDATE 会静默丢稿：先校验会话归属，再确保行存在
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);
        imUserSessionMapper.updateDraft(userId, conversationId, draftContent);
        // 清除列表缓存，确保下次加载能看到草稿
        clearConversationListCache(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pinMessage(Long conversationId, Long messageId, Long userId) {
        // 权限校验：如果是群聊，只有群主或管理员可以置顶
        assertConversationAdmin(conversationId, userId);

        // 删除该会话原有的置顶记录
        imMessageMarkerMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImMessageMarker>()
                        .eq(ImMessageMarker::getConversationId, conversationId)
                        .eq(ImMessageMarker::getMarkerType, MARKER_TYPE_CONV_PIN)
        );

        // 插入新的置顶记录
        ImMessageMarker marker = new ImMessageMarker();
        marker.setConversationId(conversationId);
        marker.setMessageId(messageId);
        marker.setUserId(userId);
        marker.setMarkerType(MARKER_TYPE_CONV_PIN);
        marker.setCreateTime(java.time.LocalDateTime.now());
        imMessageMarkerMapper.insert(marker);

        // 清除所有成员的会话列表缓存（置顶对所有人可见）
        clearAllMembersCache(conversationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unpinMessage(Long conversationId, Long userId) {
        assertConversationAdmin(conversationId, userId);

        imMessageMarkerMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImMessageMarker>()
                        .eq(ImMessageMarker::getConversationId, conversationId)
                        .eq(ImMessageMarker::getMarkerType, MARKER_TYPE_CONV_PIN)
        );

        clearAllMembersCache(conversationId);
    }

    /**
     * 校验用户是否有权操作会话（管理权限）
     */
    private void assertConversationAdmin(Long conversationId, Long userId) {
        ImConversation conv = imConversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BusinessException(ImErrorCode.CONVERSATION_NOT_FOUND, "会话不存在");
        }

        if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conv.getType())) {
            // 群与会话只认 conversation_id（target_id 在历史数据里大量错位，按它定位会判到别的群）
            java.util.List<ImGroup> groups = imGroupMapper.selectGroupsByConversationIds(
                    java.util.Collections.singletonList(conversationId));
            if (groups == null || groups.isEmpty()) {
                throw new com.itxinfei.xfim.im.exception.BusinessException("只有群主或管理员可以执行该操作");
            }
            com.itxinfei.xfim.im.domain.ImGroupMember member = imGroupMemberMapper
                    .selectImGroupMemberByGroupIdAndUserId(groups.get(0).getId(), userId);
            if (member == null || (!ROLE_OWNER.equals(member.getRole()) && !ROLE_ADMIN.equals(member.getRole()))) {
                throw new com.itxinfei.xfim.im.exception.BusinessException("只有群主或管理员可以执行该操作");
            }
        }
    }

    @Override
    public ImConversationVO getConversationById(Long conversationId, Long userId) {
        assertConversationAccess(conversationId, userId);

        // 使用BaseMapper的selectById方法
        ImConversation conversation = imConversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ImErrorCode.CONVERSATION_NOT_FOUND, "会话不存在");
        }

        ImConversationVO vo = new ImConversationVO();
        BeanUtils.copyProperties(conversation, vo);
        applyConversationState(vo, conversationId, userId);

        // 设置会话相关信息
        if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(conversation.getType()) || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(conversation.getType())) {
            // 私聊会话，获取对方用户信息
            Long peerUserId = getPeerUserId(conversationId, userId);
            if (peerUserId != null) {
                SysUser peerUser = imUserMapper.selectImUserById(peerUserId);
                if (peerUser != null) {
                    String peerName = peerUser.getNickName() != null ? peerUser.getNickName() : peerUser.getUserName();
                    vo.setPeerName(peerName);
                    vo.setPeerAvatar(peerUser.getAvatar());
                    vo.setName(peerName);
                    vo.setAvatar(peerUser.getAvatar());
                    // 修复：targetId 应该是对方用户的 ID
                    vo.setTargetId(peerUserId);
                    vo.setPeerUserId(peerUserId);
                    vo.setPeerOnline(imRedisUtil.isOnlineUser(peerUserId));
                }
            }
        } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conversation.getType())) {
            // 群聊会话：按 conversation_id 查真实群信息，取不到回退 target_id，最后回退会话自身名称
            ImGroup group = null;
            List<ImGroup> byConv = imGroupMapper.selectGroupsByConversationIds(
                    java.util.Collections.singletonList(conversation.getId()));
            if (byConv != null && !byConv.isEmpty()) {
                group = byConv.get(0);
            } else if (conversation.getTargetId() != null) {
                ImGroup byTarget = imGroupMapper.selectImGroupById(conversation.getTargetId());
                // 群上已登记了别的会话，说明不是本会话的群，不能拿来当名字
                if (byTarget != null && (byTarget.getConversationId() == null
                        || byTarget.getConversationId().equals(conversation.getId()))) {
                    group = byTarget;
                }
            }
            String groupName = group != null ? group.getName() : conversation.getName();
            if (groupName == null || groupName.isEmpty()) {
                groupName = "群聊";
            }
            String groupAvatar = group != null ? group.getAvatar() : conversation.getAvatar();
            if (groupAvatar == null || groupAvatar.isEmpty()) {
                groupAvatar = DEFAULT_GROUP_AVATAR;
            }
            vo.setPeerName(groupName);
            vo.setPeerAvatar(groupAvatar);
            vo.setName(groupName);
            vo.setAvatar(groupAvatar);
            if (group != null) {
                vo.setTargetId(group.getId());
            }
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearUnreadCount(Long userId, Long conversationId) {
        assertConversationAccess(conversationId, userId);
        ensureUserSession(conversationId, userId);

        // 将未读消息数设为0（新表 + 旧表）
        imUserSessionMapper.updateUnreadCount(userId, conversationId, 0);
        imConversationMemberMapper.updateUnreadCount(conversationId, userId, 0);

        // 同时标记会话中的所有针对该用户的@提及为已读
        imMessageMentionMapper.markAsReadByConversation(conversationId, userId);

        // 清除缓存
        clearConversationListCache(userId);
    }

    // ... (其他方法保持不变)

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPrivateConversation(Long userId, ImPrivateConversationCreateRequest request) {
        // 使用分布式锁防止两个用户同时创建同一私聊会话导致重复
        Long peerUserId = request.getPeerUserId();
        String lockKey = com.itxinfei.xfim.im.util.ImDistributedLock.LockKeys.friendRelationKey(userId, peerUserId);

        return distributedLock.executeWithLock(lockKey, 10, () -> {
            // 检查对方用户是否存在
            SysUser peerUser = imUserMapper.selectImUserById(peerUserId);
            if (peerUser == null) {
                throw new BusinessException(ImErrorCode.USER_NOT_EXIST, "对方用户不存在");
            }

            // 检查是否已经存在私聊会话（按成员精确定位；target_id 只存 minId，不能唯一标识一对用户）
            Long minId = Math.min(userId, peerUserId);
            Long maxId = Math.max(userId, peerUserId);
            ImConversation existingConversation = imConversationMapper.selectPrivateConversationByMembers(
                    CONVERSATION_TYPE_PRIVATE, userId, peerUserId);
            if (existingConversation == null) {
                existingConversation = imConversationMapper.selectPrivateConversationByMembers(
                        CONVERSATION_TYPE_SINGLE, userId, peerUserId);
            }

            Long conversationId;
            if (existingConversation != null) {
                conversationId = existingConversation.getId();
                ensureConversationMember(conversationId, userId);
                ensureConversationMember(conversationId, peerUserId);
            } else {
                // 创建会话
                ImConversation conversation = new ImConversation();
                conversation.setType(CONVERSATION_TYPE_PRIVATE);
                conversation.setTargetId(minId);
                conversation.setLastMessageId(null);
                conversation.setCreateTime(LocalDateTime.now());
                conversation.setUpdateTime(LocalDateTime.now());

                int result = imConversationMapper.insert(conversation);
                if (result <= 0) {
                    throw new BusinessException(ImErrorCode.CREATE_CONVERSATION_FAILED, "创建会话失败");
                }

                conversationId = conversation.getId();

                // 添加两个用户到会话成员
                addMemberToConversation(conversationId, userId);
                addMemberToConversation(conversationId, peerUserId);
            }

            // 清除双方缓存
            clearConversationListCache(userId);
            clearConversationListCache(peerUserId);

            return conversationId;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGroupConversation(Long userId, ImGroupConversationCreateRequest request) {
        // 旧入口也统一走群服务，避免再建出没有 im_group、target_id 为 null 的裸会话
        if (request.getGroupName() == null || request.getGroupName().isBlank()) {
            throw new BusinessException("群名称不能为空");
        }
        com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest groupRequest =
                new com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest();
        groupRequest.setName(request.getGroupName());
        groupRequest.setAvatar(request.getGroupAvatar());
        groupRequest.setMemberIds(request.getMemberIds());
        return resolveGroupConversationId(imGroupService.createGroup(groupRequest, userId));
    }

    /**
     * 群服务返回的是群ID，会话接口对外返回会话ID：按群回写的 conversation_id 换回来，缺失时退回群ID
     *
     * @param groupId 群ID
     * @return 会话ID
     */
    private Long resolveGroupConversationId(Long groupId) {
        ImGroup created = imGroupMapper.selectImGroupById(groupId);
        if (created != null && created.getConversationId() != null) {
            return created.getConversationId();
        }
        log.warn("新建群 {} 未拿到 conversation_id，退回返回群ID", groupId);
        return groupId;
    }

    @Override
    public Integer getTotalUnreadCount(Long userId) {
        Integer totalUnread = imConversationMapper.getTotalUnreadCount(userId);
        return totalUnread == null ? 0 : totalUnread;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createConversation(ImConversationCreateRequest request, Long userId) {
        // 兼容PRIVATE和SINGLE类型
        if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(request.getType()) || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(request.getType())) {
            // 创建私聊会话
            ImPrivateConversationCreateRequest privateRequest = new ImPrivateConversationCreateRequest();
            privateRequest.setPeerUserId(request.getTargetId());
            return createPrivateConversation(userId, privateRequest);
        } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(request.getType())) {
            // 建群统一委托群服务：同时创建 im_group 与会话、回写 conversation_id、同步会话成员；
            // 原来只插裸会话（target_id 为 null、无 im_group）会建出没有群管理能力的会话
            if (request.getGroupName() == null || request.getGroupName().isBlank()) {
                throw new BusinessException("群名称不能为空");
            }
            com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest groupRequest =
                    new com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest();
            groupRequest.setName(request.getGroupName());
            groupRequest.setAvatar(request.getGroupAvatar());
            groupRequest.setMemberIds(request.getMemberIds());
            return resolveGroupConversationId(imGroupService.createGroup(groupRequest, userId));
        } else {
            throw new BusinessException(ImErrorCode.INVALID_CONVERSATION_TYPE, "不支持的会话类型");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConversation(Long id, ImConversationUpdateRequest request, Long userId) {
        assertConversationAccess(id, userId);

        // 更新会话设置
        if (request.getIsPinned() != null) {
            pinConversation(userId, id, request.getIsPinned());
        }
        if (request.getIsMuted() != null) {
            muteConversation(userId, id, request.getIsMuted());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setPinned(Long id, Boolean pinned, Long userId) {
        pinConversation(userId, id, pinned);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setMuted(Long id, Boolean muted, Long userId) {
        muteConversation(userId, id, muted);
    }

    @Override
    public List<ImConversationVO> searchConversations(String keyword, Long userId) {
        List<ImConversation> conversations;
        if (keyword == null || keyword.trim().isEmpty()) {
            conversations = imConversationMapper.selectByUserId(userId);
        } else {
            conversations = imConversationMapper.searchConversations(userId, keyword);
        }
        List<ImConversationVO> voList = new ArrayList<>();

        if (conversations == null || conversations.isEmpty()) {
            return voList;
        }

        // 批量预加载数据（消除 N+1 查询）
        List<Long> convIds = conversations.stream().map(ImConversation::getId).collect(Collectors.toList());
        List<ImConversationMember> allMembers = imConversationMemberMapper.selectList(
                new LambdaQueryWrapper<ImConversationMember>()
                        .in(ImConversationMember::getConversationId, convIds)
                        .eq(ImConversationMember::getIsDeleted, 0));

        // 构建每个会话的成员列表映射
        Map<Long, List<ImConversationMember>> membersByConv = allMembers.stream()
                .collect(Collectors.groupingBy(ImConversationMember::getConversationId));

        // 收集私聊对方用户ID和群组ID
        Set<Long> peerUserIds = new HashSet<>();
        Set<Long> groupIds = new HashSet<>();
        for (ImConversation conv : conversations) {
            if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(conv.getType())
                    || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(conv.getType())) {
                List<ImConversationMember> convMembers = membersByConv.get(conv.getId());
                if (convMembers != null) {
                    convMembers.stream().map(ImConversationMember::getUserId)
                            .filter(uid -> !uid.equals(userId)).forEach(peerUserIds::add);
                }
            } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conv.getType()) && conv.getTargetId() != null) {
                groupIds.add(conv.getTargetId());
            }
        }

        Map<Long, SysUser> userMap = peerUserIds.isEmpty() ? new HashMap<>() :
                imUserMapper.selectImUserListByIds(new ArrayList<>(peerUserIds)).stream()
                        .collect(Collectors.toMap(SysUser::getUserId, u -> u, (a, b) -> a));
        Map<Long, ImGroup> groupMap = groupIds.isEmpty() ? new HashMap<>() :
                imGroupMapper.selectBatchIds(groupIds).stream()
                        .collect(Collectors.toMap(ImGroup::getId, g -> g, (a, b) -> a));
        Map<Long, ImGroup> groupByConvId = convIds.isEmpty() ? new HashMap<>() :
                imGroupMapper.selectGroupsByConversationIds(convIds).stream()
                        .filter(g -> g.getConversationId() != null)
                        .collect(Collectors.toMap(ImGroup::getConversationId, g -> g, (a, b) -> a));

        for (ImConversation conversation : conversations) {
            if (conversation != null) {
                ImConversationVO vo = new ImConversationVO();
                BeanUtils.copyProperties(conversation, vo);
                applyConversationState(vo, conversation.getId(), userId);

                // 设置会话相关信息
                // 兼容PRIVATE和SINGLE类型（历史数据可能使用SINGLE）
                if (CONVERSATION_TYPE_PRIVATE.equalsIgnoreCase(conversation.getType())
                        || CONVERSATION_TYPE_SINGLE.equalsIgnoreCase(conversation.getType())) {
                    // 私聊会话，从预加载数据获取对方用户信息
                    List<ImConversationMember> convMembers = membersByConv.get(conversation.getId());
                    Long peerUserId = null;
                    if (convMembers != null) {
                        peerUserId = convMembers.stream()
                                .map(ImConversationMember::getUserId)
                                .filter(uid -> !uid.equals(userId))
                                .findFirst().orElse(null);
                    }
                    if (peerUserId != null) {
                        SysUser peerUser = userMap.get(peerUserId);
                        if (peerUser != null) {
                            String peerName = peerUser.getNickName() != null ? peerUser.getNickName()
                                    : peerUser.getUserName();
                            String peerAvatar = peerUser.getAvatar();
                            // 设置对方信息
                            vo.setPeerName(peerName);
                            vo.setPeerAvatar(peerAvatar);
                            // 同时设置name和avatar字段（前端兼容）
                            vo.setName(peerName);
                            vo.setAvatar(peerAvatar);
                            // 修复：targetId 应该是对方用户的 ID
                            vo.setTargetId(peerUserId);
                            vo.setPeerUserId(peerUserId);
                        }
                    }
                } else if (CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conversation.getType())) {
                    // 群聊会话，从预加载数据获取信息：优先 conversation_id 精确映射，回退 target_id
                    ImGroup group = groupByConvId.get(conversation.getId());
                    if (group == null && conversation.getTargetId() != null) {
                        group = groupMap.get(conversation.getTargetId());
                    }
                    String groupAvatar;
                    String groupName;
                    if (group != null) {
                        groupName = group.getName();
                        groupAvatar = group.getAvatar();
                        if (groupAvatar == null || groupAvatar.isEmpty()) {
                            groupAvatar = DEFAULT_GROUP_AVATAR;
                        }
                    } else {
                        groupName = conversation.getName();
                        if (groupName == null || groupName.isEmpty()) {
                            groupName = "群聊";
                        }
                        groupAvatar = conversation.getAvatar();
                        if (groupAvatar == null || groupAvatar.isEmpty()) {
                            groupAvatar = DEFAULT_GROUP_AVATAR;
                        }
                    }
                    // 设置群组信息
                    vo.setPeerName(groupName);
                    vo.setPeerAvatar(groupAvatar);
                    // 同时设置name和avatar字段（前端兼容）
                    vo.setName(groupName);
                    vo.setAvatar(groupAvatar);
                }

                voList.add(vo);
            }
        }

        return voList;
    }

    /**
     * 添加成员到会话
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     */
    private void addMemberToConversation(Long conversationId, Long userId) {
        // 先检查是否已存在
        ImConversationMember existing = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (existing != null) {
            if (existing.getIsDeleted() != null && existing.getIsDeleted() == 1) {
                existing.setIsDeleted(0);
                existing.setUpdateTime(LocalDateTime.now());
                imConversationMemberMapper.updateById(existing);
            }
            ensureUserSession(conversationId, userId);
            return;
        }

        ImConversationMember member = new ImConversationMember();
        member.setConversationId(conversationId);
        member.setUserId(userId);
        member.setRole(ROLE_MEMBER);
        member.setUnreadCount(0);
        member.setIsPinned(0);
        member.setIsMuted(0);
        member.setIsDeleted(0);
        member.setCreateTime(LocalDateTime.now());
        member.setUpdateTime(LocalDateTime.now());

        try {
            imConversationMemberMapper.insertImConversationMember(member);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发插入导致重复，忽略
            log.debug("addMemberToConversation 并发插入已存在: convId={}, userId={}", conversationId, userId);
        }
        ensureUserSession(conversationId, userId);
    }

    /**
     * 获取会话中对方用户ID（仅适用于私聊）
     *
     * @param conversationId 会话ID
     * @param currentUserId  当前用户ID
     * @return 对方用户ID，如果不是私聊会话或找不到返回null
     */
    private Long getPeerUserId(Long conversationId, Long currentUserId) {
        List<ImConversationMember> members = imConversationMemberMapper.selectByConversationId(conversationId);
        if (members == null || members.isEmpty()) {
            log.warn("会话无成员: conversationId={}", conversationId);
            return null;
        }

        // 处理只有一个成员的异常情况
        // 处理只有一个成员的异常情况
        if (members.size() == 1) {
            ImConversationMember onlyMember = members.get(0);
            // 如果唯一成员是当前用户，说明对方用户还未加入会话
            if (onlyMember.getUserId().equals(currentUserId)) {
                log.warn("私聊会话只有当前用户一个成员: conversationId={}, userId={}", conversationId, currentUserId);
                return null;
            }
            // 如果唯一成员不是当前用户，直接返回该成员ID（处理异常数据）
            log.info("私聊会话只有一个成员，返回该成员作为对方用户: conversationId={}, peerUserId={}", conversationId,
                    onlyMember.getUserId());
            return onlyMember.getUserId();
        }

        // 正常情况：遍历成员找到对方用户ID
        for (ImConversationMember member : members) {
            if (!member.getUserId().equals(currentUserId)) {
                return member.getUserId();
            }
        }

        log.warn("私聊会话中找不到对方用户: conversationId={}, currentUserId={}, memberCount={}", conversationId, currentUserId,
                members.size());
        return null;
    }

    /**
     * 确保用户是会话成员，如果不存在则添加
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     */
    private void ensureConversationMember(Long conversationId, Long userId) {
        ImConversationMember existingMember = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId,
                userId);
        if (existingMember == null) {
            // 用户不在会话中，添加为成员
            addMemberToConversation(conversationId, userId);
        } else if (existingMember.getIsDeleted() != null && existingMember.getIsDeleted() == 1) {
            // 用户已被标记为删除，恢复成员状态
            existingMember.setIsDeleted(0);
            existingMember.setUpdateTime(LocalDateTime.now());
            imConversationMemberMapper.updateById(existingMember);
            ensureUserSession(conversationId, userId);
            ImUserSession userSession = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
            if (userSession != null && userSession.getIsDeleted() != null && userSession.getIsDeleted() == 1) {
                userSession.setIsDeleted(0);
                userSession.setDeletedTime(null);
                userSession.setUpdateTime(LocalDateTime.now());
                imUserSessionMapper.updateById(userSession);
            }
        } else {
            ensureUserSession(conversationId, userId);
        }
    }

    @Override
    public int getUserConversationCount(Long userId) {
        return imConversationMapper.countByUserId(userId);
    }

    private void assertConversationAccess(Long conversationId, Long userId) {
        ImConversationMember member = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member != null && (member.getIsDeleted() == null || member.getIsDeleted() == 0)) {
            return;
        }
        ImUserSession userSession = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
        if (userSession != null && (userSession.getIsDeleted() == null || userSession.getIsDeleted() == 0)) {
            return;
        }
        throw new BusinessException(ImErrorCode.CONVERSATION_NOT_FOUND, "会话不存在或无权限访问");
    }

    private void ensureUserSession(Long conversationId, Long userId) {
        ImUserSession userSession = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
        if (userSession != null) {
            // 被踢/退群时这里会被标记删除，重新入会话必须复活，否则会话列表里看不到
            if (userSession.getIsDeleted() != null && userSession.getIsDeleted() == 1) {
                userSession.setIsDeleted(0);
                userSession.setUpdateTime(LocalDateTime.now());
                imUserSessionMapper.updateById(userSession);
            }
            return;
        }
        ImUserSession newSession = new ImUserSession();
        newSession.setConversationId(conversationId);
        newSession.setUserId(userId);
        newSession.setIsPinned(0);
        newSession.setIsMuted(0);
        newSession.setIsArchived(0);
        newSession.setUnreadCount(0);
        newSession.setIsDeleted(0);
        newSession.setCreateTime(LocalDateTime.now());
        newSession.setUpdateTime(LocalDateTime.now());
        try {
            imUserSessionMapper.insert(newSession);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发插入时另一个线程已创建，忽略即可
            log.debug("ensureUserSession 并发插入已存在: conversationId={}, userId={}", conversationId, userId);
        }
    }

    private void applyConversationState(ImConversationVO vo, Long conversationId, Long userId) {
        ImUserSession userSession = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
        if (userSession != null && (userSession.getIsDeleted() == null || userSession.getIsDeleted() == 0)) {
            vo.setUnreadCount(userSession.getUnreadCount());
            vo.setIsPinned(userSession.getIsPinned() != null && userSession.getIsPinned() == 1 ? 1 : 0);
            vo.setIsMuted(userSession.getIsMuted() != null && userSession.getIsMuted() == 1 ? 1 : 0);
            vo.setLastReadMessageId(userSession.getLastReadMessageId());
            return;
        }

        ImConversationMember member = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            vo.setUnreadCount(0);
            vo.setIsPinned(0);
            vo.setIsMuted(0);
            vo.setLastReadMessageId(null);
            return;
        }
        vo.setUnreadCount(member.getUnreadCount());
        vo.setIsPinned(member.getIsPinned() != null && member.getIsPinned() == 1 ? 1 : 0);
        vo.setIsMuted(member.getIsMuted() != null && member.getIsMuted() == 1 ? 1 : 0);
        vo.setLastReadMessageId(member.getLastReadMessageId());
    }
}
