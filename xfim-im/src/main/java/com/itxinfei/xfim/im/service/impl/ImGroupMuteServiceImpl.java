package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImGroup;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImGroupMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.service.ImGroupMuteService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 群组禁言服务实现
 *
 * @author itxinfei
 */
@Service
public class ImGroupMuteServiceImpl implements ImGroupMuteService {

    private static final String ROLE_OWNER = "OWNER";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final int ALL_MUTED_ON = 1;
    private static final int ALL_MUTED_OFF = 0;

    @Autowired
    private ImGroupMapper groupMapper;

    @Autowired
    private ImGroupMemberMapper groupMemberMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "group_mute", key = "#groupId")
    public void setAllMuted(Long groupId, Boolean allMuted, Long operatorId) {
        // 验证操作者权限：只有群主可以设置全员禁言
        ImGroup group = groupMapper.selectImGroupById(groupId);
        if (group == null) {
            BusinessExceptionHelper.throwGroupNotFound();
        }

        ImGroupMember operator = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        if (!ROLE_OWNER.equals(operator.getRole())) {
            BusinessExceptionHelper.throwOnlyOwnerCanMuteAll();
        }

        // 设置全员禁言
        group.setAllMuted(allMuted ? ALL_MUTED_ON : ALL_MUTED_OFF);
        groupMapper.updateImGroup(group);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void muteMember(Long groupId, Long userId, Integer muteDuration, Long operatorId) {
        // 验证操作者权限：只有群主和管理员可以禁言成员
        ImGroupMember operator = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String operatorRole = operator.getRole();
        boolean isOwner = ROLE_OWNER.equals(operatorRole);
        boolean isAdmin = ROLE_ADMIN.equals(operatorRole);

        if (!isOwner && !isAdmin) {
            BusinessExceptionHelper.throwOnlyAdminCanMute();
        }

        // 获取被禁言成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwGroupMemberNotFound();
        }

        // 管理员不能禁言群主和其他管理员
        String memberRole = member.getRole();
        if (isAdmin && (ROLE_OWNER.equals(memberRole) || ROLE_ADMIN.equals(memberRole))) {
            BusinessExceptionHelper.throwCannotMuteAdmin();
        }

        // 计算禁言结束时间
        LocalDateTime muteEndTime = LocalDateTime.now().plusMinutes(muteDuration);
        groupMemberMapper.updateMuteState(groupId, userId, 1, muteEndTime);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unmuteMember(Long groupId, Long userId, Long operatorId) {
        // 验证操作者权限：只有群主和管理员可以解除禁言
        ImGroupMember operator = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String operatorRole = operator.getRole();
        boolean isOwner = ROLE_OWNER.equals(operatorRole);
        boolean isAdmin = ROLE_ADMIN.equals(operatorRole);

        if (!isOwner && !isAdmin) {
            BusinessExceptionHelper.throwOnlyAdminCanUnmute();
        }

        // 获取被解除禁言成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwGroupMemberNotFound();
        }

        // 解除禁言：mute_end_time 必须能清成 NULL
        groupMemberMapper.clearMute(groupId, userId);
    }

    @Override
    public boolean isUserMuted(Long groupId, Long userId) {
        // 检查个人禁言状态
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            return false;
        }

        // 管理员和群主不受禁言限制
        String role = member.getRole();
        if (ROLE_OWNER.equals(role) || ROLE_ADMIN.equals(role)) {
            return false;
        }

        // 检查是否在禁言期内
        LocalDateTime muteEndTime = member.getMuteEndTime();
        if (muteEndTime != null && muteEndTime.isAfter(LocalDateTime.now())) {
            return true;
        }

        // 检查是否全员禁言
        return isAllMuted(groupId);
    }

    @Override
    public LocalDateTime getMuteEndTime(Long groupId, Long userId) {
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            return null;
        }

        LocalDateTime muteEndTime = member.getMuteEndTime();
        if (muteEndTime != null && muteEndTime.isAfter(LocalDateTime.now())) {
            return muteEndTime;
        }

        return null;
    }

    @Override
    @Cacheable(value = "group_mute", key = "#groupId", unless = "#result == false")
    public boolean isAllMuted(Long groupId) {
        ImGroup group = groupMapper.selectImGroupById(groupId);
        return group != null && group.getAllMuted() != null && group.getAllMuted() == ALL_MUTED_ON;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchMuteMembers(Long groupId, List<Long> userIds, Integer muteDuration, Long operatorId) {
        // 验证操作者权限
        ImGroupMember operator = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, operatorId);
        if (operator == null) {
            throw new BusinessException("您不是该群组成员");
        }

        String operatorRole = operator.getRole();
        boolean isOwner = ROLE_OWNER.equals(operatorRole);
        boolean isAdmin = ROLE_ADMIN.equals(operatorRole);

        if (!isOwner && !isAdmin) {
            throw new BusinessException("只有群主和管理员可以禁言成员");
        }

        // 计算禁言结束时间
        LocalDateTime muteEndTime = LocalDateTime.now().plusMinutes(muteDuration);

        // 逐个校验并落库：固定 SET 保证 is_muted 与到期时间一起写，管理员/群主跳过
        for (Long userId : userIds) {
            ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
            if (member == null) {
                continue;
            }
            String memberRole = member.getRole();
            if (isAdmin && (ROLE_OWNER.equals(memberRole) || ROLE_ADMIN.equals(memberRole))) {
                continue;
            }
            groupMemberMapper.updateMuteState(groupId, userId, 1, muteEndTime);
        }
    }
}
