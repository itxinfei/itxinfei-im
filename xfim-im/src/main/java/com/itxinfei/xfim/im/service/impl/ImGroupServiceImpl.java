package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImGroup;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.domain.ImUserSession;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest;
import com.itxinfei.xfim.im.dto.group.ImGroupUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.mapper.ImUserSessionMapper;
import com.itxinfei.xfim.im.service.ImGroupService;
import com.itxinfei.xfim.im.util.BeanCopyUtil;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.group.ImGroupMemberVO;
import com.itxinfei.xfim.im.vo.group.ImGroupVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 群组服务实现
 *
 * @author itxinfei
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImGroupServiceImpl implements ImGroupService {

    private static final Logger log = LoggerFactory.getLogger(ImGroupServiceImpl.class);

    private static final String ROLE_OWNER = "OWNER";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_MEMBER = "MEMBER";
    private static final String GROUP_TYPE_PRIVATE = "PRIVATE";
    private static final String GROUP_STATUS_NORMAL = "NORMAL";
    private static final String CONVERSATION_TYPE_GROUP = "GROUP";

    private final ImGroupMapper imGroupMapper;
    private final ImGroupMemberMapper imGroupMemberMapper;
    private final ImSysUserMapper imUserMapper;
    private final ImConversationMapper imConversationMapper;
    private final com.itxinfei.xfim.im.util.ImRedisUtil imRedisUtil;
    private final ImConversationMemberMapper imConversationMemberMapper;
    private final ImUserSessionMapper imUserSessionMapper;

    /**
     * 构造器注入依赖
     */
    public ImGroupServiceImpl(ImGroupMapper imGroupMapper,
                              ImGroupMemberMapper imGroupMemberMapper,
                              ImSysUserMapper imUserMapper,
                              ImConversationMapper imConversationMapper,
                              com.itxinfei.xfim.im.util.ImRedisUtil imRedisUtil,
                              ImConversationMemberMapper imConversationMemberMapper,
                              ImUserSessionMapper imUserSessionMapper) {
        this.imGroupMapper = imGroupMapper;
        this.imGroupMemberMapper = imGroupMemberMapper;
        this.imUserMapper = imUserMapper;
        this.imConversationMapper = imConversationMapper;
        this.imRedisUtil = imRedisUtil;
        this.imConversationMemberMapper = imConversationMemberMapper;
        this.imUserSessionMapper = imUserSessionMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGroup(ImGroupCreateRequest request, Long userId) {
        SysUser owner = imUserMapper.selectImUserById(userId);
        if (owner == null) {
            BusinessExceptionHelper.throwUserNotFound();
        }

        ImGroup group = new ImGroup();
        group.setName(request.getName());
        group.setOwnerId(userId);
        group.setAvatar(request.getAvatar());
        group.setDescription(request.getDescription());
        // 使用Optional优化参数默认值设置
        group.setType(Optional.ofNullable(request.getType()).orElse(GROUP_TYPE_PRIVATE));
        group.setMaxMembers(Optional.ofNullable(request.getMemberLimit())
                .orElse(SystemConstants.DEFAULT_GROUP_MEMBER_LIMIT));
        group.setMemberCount(1);
        group.setStatus(GROUP_STATUS_NORMAL);
        group.setCreateTime(LocalDateTime.now());
        group.setUpdateTime(LocalDateTime.now());

        imGroupMapper.insertImGroup(group);

        // 创建群组对应的会话（确保群组在会话列表中显示）
        ImConversation conversation = new ImConversation();
        conversation.setType(CONVERSATION_TYPE_GROUP);
        conversation.setTargetId(group.getId()); // 关联群组ID
        conversation.setName(group.getName());
        conversation.setAvatar(group.getAvatar());
        conversation.setLastMessageId(null);
        conversation.setCreateTime(LocalDateTime.now());
        conversation.setUpdateTime(LocalDateTime.now());
        imConversationMapper.insert(conversation);

        // 回写群与会话的关联：后续加成员、查会话只认这条映射，不再按 target_id 猜（库里 target_id 不唯一）
        imGroupMapper.updateConversationId(group.getId(), conversation.getId());
        group.setConversationId(conversation.getId());

        ImGroupMember ownerMember = new ImGroupMember();
        ownerMember.setGroupId(group.getId());
        ownerMember.setUserId(userId);
        ownerMember.setRole(ROLE_OWNER);
        ownerMember.setJoinedTime(LocalDateTime.now());
        ownerMember.setCreateTime(LocalDateTime.now());
        ownerMember.setUpdateTime(LocalDateTime.now());
        imGroupMemberMapper.insertImGroupMember(ownerMember);

        // 添加群主到会话成员
        addConversationMember(conversation.getId(), userId, ROLE_OWNER);

        if (request.getMemberIds() != null && !request.getMemberIds().isEmpty()) {
            // 批量插入群组成员（1次INSERT替代N次）
            LocalDateTime now = LocalDateTime.now();
            List<ImGroupMember> members = request.getMemberIds().stream().map(memberId -> {
                ImGroupMember member = new ImGroupMember();
                member.setGroupId(group.getId());
                member.setUserId(memberId);
                member.setRole(ROLE_MEMBER);
                member.setInviterId(userId);
                member.setJoinedTime(now);
                member.setCreateTime(now);
                member.setUpdateTime(now);
                return member;
            }).collect(Collectors.toList());
            imGroupMemberMapper.batchInsert(members);

            // 逐个添加到会话（会话成员表需要单独处理）
            for (Long memberId : request.getMemberIds()) {
                addConversationMember(conversation.getId(), memberId, ROLE_MEMBER);
            }

            // 原子更新成员数
            imGroupMapper.adjustMemberCount(group.getId(), request.getMemberIds().size());
        }

        return group.getId();
    }

    @Override
    public void updateGroup(Long groupId, ImGroupUpdateRequest request, Long userId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        ImGroupMember operator = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (operator == null || (!ROLE_OWNER.equals(operator.getRole()) && !ROLE_ADMIN.equals(operator.getRole()))) {
            BusinessExceptionHelper.throwNoPermission("无权限修改群组信息");
        }

        if (request.getName() != null) {
            group.setName(request.getName());
        }
        if (request.getAvatar() != null) {
            group.setAvatar(request.getAvatar());
        }
        if (request.getNotice() != null) {
            group.setNotice(request.getNotice());
        }
        if (request.getDescription() != null) {
            group.setDescription(request.getDescription());
        }
        if (request.getMemberLimit() != null) {
            group.setMaxMembers(request.getMemberLimit());
        }
        group.setUpdateTime(LocalDateTime.now());
        imGroupMapper.updateImGroup(group);

        // 群名/头像同步到会话，否则会话列表与详情仍显示旧名
        Long conversationId = group.getConversationId();
        if (conversationId != null) {
            ImConversation conversation = imConversationMapper.selectById(conversationId);
            if (conversation != null) {
                conversation.setName(group.getName());
                conversation.setAvatar(group.getAvatar());
                conversation.setUpdateTime(LocalDateTime.now());
                imConversationMapper.updateById(conversation);
            }
            // 会话列表有 5 分钟缓存，不清会继续显示旧群名
            List<ImConversationMember> members = imConversationMemberMapper.selectByConversationId(conversationId);
            if (members != null) {
                for (ImConversationMember member : members) {
                    if (member != null && member.getUserId() != null) {
                        imRedisUtil.delete(SystemConstants.CACHE_KEY_CONVERSATION_LIST + member.getUserId());
                    }
                }
            }
        }

        // 清除缓存
        imRedisUtil.evictGroupInfo(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dismissGroup(Long groupId, Long userId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        if (!userId.equals(group.getOwnerId())) {
            BusinessExceptionHelper.throwOwnerOnly();
        }

        group.setIsDeleted(1);
        group.setDeletedTime(LocalDateTime.now());
        group.setUpdateTime(LocalDateTime.now());
        imGroupMapper.updateImGroup(group);

        imGroupMemberMapper.deleteImGroupMemberSoftByGroupIds(java.util.Collections.singletonList(groupId));

        // 解散后会话必须一起标记删除（软删），否则仍留在成员的会话列表里还能点进群聊
        dismissConversation(group.getConversationId());

        // 清除缓存
        imRedisUtil.evictGroupInfo(groupId);
    }

    @Override
    public ImGroupVO getGroupById(Long groupId, Long userId) {
        // 使用缓存获取群组信息
        ImGroupVO vo = imRedisUtil.getOrLoadGroupInfo(groupId, ImGroupVO.class, () -> {
            ImGroup group = imGroupMapper.selectImGroupById(groupId);
            if (group == null) {
                BusinessExceptionHelper.throwGroupNotFound();
            }
            ImGroupVO groupVO = new ImGroupVO();
            BeanUtils.copyProperties(group, groupVO);

            SysUser owner = imUserMapper.selectImUserById(group.getOwnerId());
            if (owner != null) {
                groupVO.setOwnerName(owner.getNickName());
            }
            return groupVO;
        });

        // 个人角色信息不缓存，实时查询
        ImGroupMember myMember = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (myMember == null) {
            // 非成员只能看到基础信息（名称/头像/人数/类型）；公告、描述、群主、二维码等仅成员可见。
            // 必须复制一份再脱敏，直接改会污染 Redis 里的共享缓存对象。
            ImGroupVO sanitized = new ImGroupVO();
            BeanUtils.copyProperties(vo, sanitized);
            sanitized.setOwnerId(null);
            sanitized.setOwnerName(null);
            sanitized.setNotice(null);
            sanitized.setDescription(null);
            sanitized.setMemberLimit(null);
            sanitized.setQrcodeUrl(null);
            sanitized.setQrcodeExpireTime(null);
            sanitized.setMyRole(null);
            sanitized.setIsMuted(null);
            return sanitized;
        }

        vo.setMyRole(myMember.getRole());
        vo.setIsMuted(myMember.getMuteEndTime() != null && myMember.getMuteEndTime().isAfter(LocalDateTime.now()));

        return vo;
    }

    @Override
    public List<ImGroupVO> getUserGroups(Long userId) {
        ImGroupMember query = new ImGroupMember();
        query.setUserId(userId);
        List<ImGroupMember> memberList = imGroupMemberMapper.selectImGroupMemberList(query);

        List<Long> groupIds = memberList.stream()
                .map(ImGroupMember::getGroupId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, ImGroup> groupMap = new HashMap<>();
        if (!groupIds.isEmpty()) {
            List<ImGroup> groups = imGroupMapper.selectBatchIds(groupIds);
            groups.forEach(group -> groupMap.put(group.getId(), group));
        }

        return memberList.stream()
                .map(member -> {
                    ImGroup group = groupMap.get(member.getGroupId());
                    if (group == null || group.getIsDeleted() != 0) {
                        return null;
                    }
                    return BeanCopyUtil.copyAndSet(group, ImGroupVO.class, vo -> {
                        vo.setMyRole(member.getRole());
                        vo.setIsMuted(member.getMuteEndTime() != null && member.getMuteEndTime().isAfter(LocalDateTime.now()));
                    });
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public List<ImGroupMemberVO> getGroupMembers(Long groupId, Long userId) {
        // 校验请求者是否为群组成员，防止IDOR
        ImGroupMember requester = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (requester == null) {
            throw new BusinessException("无权查看群成员列表");
        }

        List<ImGroupMember> memberList = imGroupMemberMapper.selectImGroupMemberListByGroupId(groupId);

        List<Long> userIds = memberList.stream()
                .map(ImGroupMember::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = imUserMapper.selectImUserListByIds(userIds);
            users.forEach(user -> userMap.put(user.getUserId(), user));
        }

        return memberList.stream()
                .map(member -> {
                    SysUser user = userMap.get(member.getUserId());
                    return BeanCopyUtil.copyAndSet(member, ImGroupMemberVO.class, vo -> {
                        // 使用Optional优化用户信息设置
                        Optional.ofNullable(user).ifPresent(u -> {
                            vo.setUserName(u.getNickName());
                            vo.setUserAvatar(u.getAvatar());
                        });
                        vo.setIsMuted(Optional.ofNullable(member.getMuteEndTime())
                                .map(endTime -> endTime.isAfter(LocalDateTime.now()))
                                .orElse(false));
                    });
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMembers(Long groupId, List<Long> userIds, Long operatorId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        ImGroupMember operator = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null || (!ROLE_OWNER.equals(operator.getRole()) && !ROLE_ADMIN.equals(operator.getRole()))) {
            BusinessExceptionHelper.throwNoPermission("无权限添加成员");
        }

        // 群与会话的映射只认建群时写入的 conversation_id；缺失就不再按 target_id 猜（库里不唯一，会命中别的群）
        Long conversationId = group.getConversationId();
        if (conversationId == null) {
            log.warn("群 {} 未关联会话（conversation_id 为空），本次新增成员不会同步到会话列表", groupId);
        }

        int addedCount = 0;
        for (Long userId : userIds) {
            // 检查成员数量上限（每次添加前检查，防止超限）
            ImGroup currentGroup = imGroupMapper.selectImGroupById(groupId);
            if (currentGroup.getMemberCount() + addedCount >= currentGroup.getMaxMembers()) {
                break;
            }

            // 含已删记录的查询：被踢/退群的老记录可以复活，避免每次进出群都新增行
            ImGroupMember existing = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserIdAny(groupId, userId);
            if (existing != null) {
                if (existing.getIsDeleted() == null || existing.getIsDeleted() == 0) {
                    continue;
                }
                // 复活旧记录，同时清掉历史禁言状态
                imGroupMemberMapper.restoreImGroupMember(existing.getId(), ROLE_MEMBER, null);
                if (conversationId != null) {
                    addConversationMember(conversationId, userId, ROLE_MEMBER);
                }
                addedCount++;
                continue;
            }

            ImGroupMember member = new ImGroupMember();
            member.setGroupId(groupId);
            member.setUserId(userId);
            member.setRole(ROLE_MEMBER);
            member.setInviterId(operatorId);
            member.setJoinedTime(LocalDateTime.now());
            member.setCreateTime(LocalDateTime.now());
            member.setUpdateTime(LocalDateTime.now());
            imGroupMemberMapper.insertImGroupMember(member);
            addedCount++;

            // 添加成员到会话
            if (conversationId != null) {
                addConversationMember(conversationId, userId, ROLE_MEMBER);
            }
        }

        if (addedCount > 0) {
            // 原子更新成员数
            imGroupMapper.adjustMemberCount(groupId, addedCount);

            // 清除缓存
            imRedisUtil.evictGroupInfo(groupId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMembers(Long groupId, List<Long> userIds, Long operatorId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        ImGroupMember operator = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null || (!ROLE_OWNER.equals(operator.getRole()) && !ROLE_ADMIN.equals(operator.getRole()))) {
            BusinessExceptionHelper.throwNoPermission("无权限移除成员");
        }

        int removedCount = 0;
        for (Long userId : userIds) {
            if (userId.equals(group.getOwnerId())) {
                BusinessExceptionHelper.throwCannotRemoveOwner();
            }

            ImGroupMember member = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
            if (member != null) {
                if (ROLE_OWNER.equals(member.getRole())) {
                    BusinessExceptionHelper.throwCannotRemoveOwner();
                }
                if (ROLE_ADMIN.equals(member.getRole()) && !ROLE_OWNER.equals(operator.getRole())) {
                            BusinessExceptionHelper.throwNotAllowed("管理员不能移除其他管理员");
                        }
                imGroupMemberMapper.deleteImGroupMemberSoftById(member.getId());
                // 同时要把会话成员摘掉，否则被踢的人仍算会话成员，照样能收发该群消息
                removeConversationMember(group.getConversationId(), userId);
                removedCount++;
            }
        }

        // 原子更新成员数
        if (removedCount > 0) {
            imGroupMapper.adjustMemberCount(groupId, -removedCount);
        }

        // 清除缓存
        imRedisUtil.evictGroupInfo(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void quitGroup(Long groupId, Long userId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        if (userId.equals(group.getOwnerId())) {
            BusinessExceptionHelper.throwNotAllowed("群主不能退出群组，请先转让群主或解散群组");
        }

        ImGroupMember member = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotInGroup();
        }

        imGroupMemberMapper.deleteImGroupMemberSoftById(member.getId());

        // 退群同样要摘掉会话成员，否则该用户仍能收到并往该群发消息
        removeConversationMember(group.getConversationId(), userId);

        // 原子更新成员数
        imGroupMapper.adjustMemberCount(groupId, -1);

        // 清除缓存
        imRedisUtil.evictGroupInfo(groupId);
    }

    @Override
    public void setAdmin(Long groupId, Long userId, Boolean isAdmin, Long operatorId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        if (!operatorId.equals(group.getOwnerId())) {
            BusinessExceptionHelper.throwOwnerOnly();
        }

        ImGroupMember member = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotInGroup();
        }

        if (userId.equals(operatorId)) {
            BusinessExceptionHelper.throwNotAllowed("不能修改自己的角色");
        }

        if (isAdmin) {
            member.setRole(ROLE_ADMIN);
        } else {
            member.setRole(ROLE_MEMBER);
        }
        member.setUpdateTime(LocalDateTime.now());
        imGroupMemberMapper.updateImGroupMember(member);

        // 群内角色变了，会话成员的角色也要跟着改，否则会话侧展示的「群主/管理员」长期是旧值
        syncConversationRole(group, userId, member.getRole());

        // 虽然群组基本信息没变，但成员角色变了，可能影响展示，暂时不清除groupInfo，因为groupInfo主要是群组描述等。
        // 但是getGroupById不返回成员列表。
        // 所以这里不需要evictGroupInfo。
    }

    /**
     * 同步会话成员角色：群与会话的映射只认 im_group.conversation_id
     */
    private void syncConversationRole(ImGroup group, Long userId, String role) {
        Long conversationId = group.getConversationId();
        if (conversationId == null || role == null) {
            return;
        }
        ImConversationMember convMember = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId,
                userId);
        if (convMember == null || role.equals(convMember.getRole())) {
            return;
        }
        convMember.setRole(role);
        convMember.setUpdateTime(LocalDateTime.now());
        imConversationMemberMapper.updateById(convMember);
    }

    @Override
    public void muteMember(Long groupId, Long userId, Long duration, Long operatorId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        ImGroupMember operator = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null || (!ROLE_OWNER.equals(operator.getRole()) && !ROLE_ADMIN.equals(operator.getRole()))) {
            BusinessExceptionHelper.throwNoPermission("无权限禁言成员");
        }

        ImGroupMember member = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotInGroup();
        }

        if (ROLE_OWNER.equals(member.getRole())) {
            BusinessExceptionHelper.throwNotAllowed("不能禁言群主");
        }

        if (ROLE_ADMIN.equals(member.getRole()) && !ROLE_OWNER.equals(operator.getRole())) {
            BusinessExceptionHelper.throwNotAllowed("管理员不能禁言其他管理员");
        }

        // 禁言时长为正数则设到期时间；否则视为解除禁言（mute_end_time 必须能被清空）
        if (duration != null && duration > 0) {
            imGroupMemberMapper.updateMuteState(groupId, userId, 1, LocalDateTime.now().plusMinutes(duration));
        } else {
            imGroupMemberMapper.clearMute(groupId, userId);
        }

        // 不需要清除groupInfo
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferOwner(Long groupId, Long newOwnerId, Long operatorId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        if (!operatorId.equals(group.getOwnerId())) {
            BusinessExceptionHelper.throwOwnerOnly();
        }

        if (newOwnerId.equals(operatorId)) {
            BusinessExceptionHelper.throwNotAllowed("不能转让给自己");
        }

        ImGroupMember newOwner = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, newOwnerId);
        if (newOwner == null) {
            BusinessExceptionHelper.throwNotAllowed("新群主不在群组中");
        }

        ImGroupMember oldOwner = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (oldOwner == null) {
            BusinessExceptionHelper.throwNotInGroup();
        }

        oldOwner.setRole(ROLE_ADMIN);
        oldOwner.setUpdateTime(LocalDateTime.now());
        imGroupMemberMapper.updateImGroupMember(oldOwner);

        newOwner.setRole(ROLE_OWNER);
        newOwner.setUpdateTime(LocalDateTime.now());
        imGroupMemberMapper.updateImGroupMember(newOwner);

        group.setOwnerId(newOwnerId);
        group.setUpdateTime(LocalDateTime.now());
        imGroupMapper.updateImGroup(group);

        // 会话侧角色同步：新群主 OWNER、原群主降为 ADMIN
        syncConversationRole(group, newOwnerId, ROLE_OWNER);
        syncConversationRole(group, operatorId, ROLE_ADMIN);

        // 清除缓存
        imRedisUtil.evictGroupInfo(groupId);
    }

    /**
     * 添加成员到会话
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     * @param role           会话角色（OWNER/MEMBER）
     */
    private void addConversationMember(Long conversationId, Long userId, String role) {
        ImConversationMember existing = imConversationMemberMapper.selectByConversationIdAndUserId(conversationId,
                userId);
        if (existing != null) {
            if (existing.getIsDeleted() != null && existing.getIsDeleted() == 1) {
                existing.setIsDeleted(0);
                existing.setUpdateTime(LocalDateTime.now());
                imConversationMemberMapper.updateById(existing);
            }
            restoreUserSession(conversationId, userId);
            return;
        }

        ImConversationMember member = new ImConversationMember();
        member.setConversationId(conversationId);
        member.setUserId(userId);
        member.setRole(role);
        member.setUnreadCount(0);
        member.setIsPinned(0);
        member.setIsMuted(0);
        member.setIsDeleted(0);
        member.setCreateTime(LocalDateTime.now());
        member.setUpdateTime(LocalDateTime.now());
        imConversationMemberMapper.insertImConversationMember(member);
        restoreUserSession(conversationId, userId);
    }

    /**
     * 恢复（或创建）用户会话状态：被踢/退群时 im_user_session 被标记删除，重新入群必须复活，否则会话列表依旧看不到
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     */
    private void restoreUserSession(Long conversationId, Long userId) {
        ImUserSession session = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
        if (session != null) {
            if (session.getIsDeleted() != null && session.getIsDeleted() == 1) {
                session.setIsDeleted(0);
                session.setUpdateTime(LocalDateTime.now());
                imUserSessionMapper.updateById(session);
            }
            // 踢人期间列表缓存里可能已写成「不含该会话」，重新入群必须清掉
            imRedisUtil.delete(SystemConstants.CACHE_KEY_CONVERSATION_LIST + userId);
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
            log.debug("restoreUserSession 并发插入已存在: conversationId={}, userId={}", conversationId, userId);
        }
        imRedisUtil.delete(SystemConstants.CACHE_KEY_CONVERSATION_LIST + userId);
    }

    /**
     * 把用户从群会话里摘掉（标记删除）：会话成员表 + 旧用户会话表 + 会话列表缓存。
     * 移除成员、退群、解散群都要走这里，否则被踢的人仍算会话成员，还能收发该群消息。
     *
     * @param conversationId 会话ID，为空说明群还没关联会话，跳过
     * @param userId         用户ID
     */
    private void removeConversationMember(Long conversationId, Long userId) {
        if (conversationId == null || userId == null) {
            log.warn("群未关联会话（conversation_id 为空），跳过会话成员摘除 userId={}", userId);
            return;
        }
        imConversationMemberMapper.markAsDeleted(conversationId, userId);
        imUserSessionMapper.markDeleted(userId, conversationId);
        imRedisUtil.delete(SystemConstants.CACHE_KEY_CONVERSATION_LIST + userId);
    }

    /**
     * 解散群时把会话整体标记删除，并逐个摘掉会话成员（含旧用户会话表与列表缓存）
     *
     * @param conversationId 会话ID，为空说明群还没关联会话，跳过
     */
    private void dismissConversation(Long conversationId) {
        if (conversationId == null) {
            log.warn("群未关联会话（conversation_id 为空），解散时跳过会话清理");
            return;
        }
        ImConversation conversation = imConversationMapper.selectById(conversationId);
        if (conversation != null) {
            conversation.setIsDeleted(1);
            conversation.setDeletedTime(LocalDateTime.now());
            conversation.setUpdateTime(LocalDateTime.now());
            imConversationMapper.updateById(conversation);
        }
        List<ImConversationMember> members = imConversationMemberMapper.selectByConversationId(conversationId);
        if (members != null) {
            for (ImConversationMember member : members) {
                if (member != null && member.getUserId() != null) {
                    removeConversationMember(conversationId, member.getUserId());
                }
            }
        }
    }

    @Override
    public IPage<ImGroup> getGroupPage(Page<ImGroup> page, String keyword) {
        return imGroupMapper.selectGroupPage(page, keyword);
    }

    @Override
    public ImGroup getGroupByIdForAdmin(Long groupId) {
        return imGroupMapper.selectImGroupById(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dissolveGroupForAdmin(Long groupId) {
        ImGroup group = imGroupMapper.selectImGroupById(groupId);
        if (group == null) {
            throw new BusinessException("群组不存在");
        }
        group.setIsDeleted(1);
        group.setDeletedTime(LocalDateTime.now());
        imGroupMapper.updateImGroup(group);
        imGroupMemberMapper.deleteImGroupMemberSoftByGroupIds(java.util.Collections.singletonList(groupId));
        // 后台解散同样要把会话和会话成员标记删除
        dismissConversation(group.getConversationId());
        imRedisUtil.evictGroupInfo(groupId);
    }

    @Override
    public void updateGroupForAdmin(ImGroup group) {
        imGroupMapper.updateImGroup(group);
        imRedisUtil.evictGroupInfo(group.getId());
    }

    @Override
    public long countActiveGroups() {
        return imGroupMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImGroup>()
                        .eq(ImGroup::getIsDeleted, 0));
    }

    @Override
    public List<Map<String, Object>> getGroupMembersForAdmin(Long groupId) {
        List<Map<String, Object>> members = imGroupMemberMapper.selectMembersByGroupId(groupId);
        for (Map<String, Object> member : members) {
            String role = (String) member.get("role");
            if (ROLE_OWNER.equals(role)) {
                member.put("roleDisplay", "群主");
            } else if (ROLE_ADMIN.equals(role)) {
                member.put("roleDisplay", "管理员");
            } else {
                member.put("roleDisplay", "成员");
            }
        }
        return members;
    }

    @Override
    public void removeGroupMemberForAdmin(Long groupId, Long userId) {
        imGroupMemberMapper.deleteImGroupMemberSoftByGroupIdAndUserId(groupId, userId);
    }
}
