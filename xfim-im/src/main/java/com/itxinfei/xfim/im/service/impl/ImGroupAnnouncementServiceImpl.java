package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImGroupAnnouncement;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImGroupAnnouncementMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.service.ImGroupAnnouncementService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 群组公告服务实现
 *
 * @author itxinfei
 */
@Service
public class ImGroupAnnouncementServiceImpl implements ImGroupAnnouncementService {

    private static final String ROLE_OWNER = "OWNER";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final int ANNOUNCEMENT_STATUS_ACTIVE = 1;
    private static final int ANNOUNCEMENT_STATUS_RECALLED = 0;

    @Autowired
    private ImGroupAnnouncementMapper announcementMapper;

    @Autowired
    private ImGroupMemberMapper groupMemberMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAnnouncement(Long groupId, String content, Integer type, String attachmentUrl,
                                   Integer isPinned, LocalDateTime expireTime, Long senderId) {
        // 验证用户是否为群主或管理员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, senderId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String role = member.getRole();
        if (!ROLE_OWNER.equals(role) && !ROLE_ADMIN.equals(role)) {
            BusinessExceptionHelper.throwOnlyOwnerOrAdminCanPublishAnnouncement();
        }

        // 创建公告
        ImGroupAnnouncement announcement = new ImGroupAnnouncement();
        announcement.setGroupId(groupId);
        announcement.setSenderId(senderId);
        announcement.setContent(content);
        announcement.setType(type != null ? type : 1);
        announcement.setAttachmentUrl(attachmentUrl);
        announcement.setIsPinned(isPinned != null ? isPinned : 0);
        announcement.setStatus(ANNOUNCEMENT_STATUS_ACTIVE);
        announcement.setExpireTime(expireTime);
        announcement.setCreateTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());

        announcementMapper.insert(announcement);
        return announcement.getId();
    }

    @Override
    public List<ImGroupAnnouncement> getAnnouncements(Long groupId, Long userId) {
        // 验证用户是否为群组成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        return announcementMapper.selectByGroupId(groupId);
    }

    @Override
    public List<ImGroupAnnouncement> getValidAnnouncements(Long groupId, Long userId) {
        // 验证用户是否为群组成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        return announcementMapper.selectValidByGroupId(groupId);
    }

    @Override
    public List<ImGroupAnnouncement> getPinnedAnnouncements(Long groupId, Long userId) {
        // 验证用户是否为群组成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        return announcementMapper.selectPinnedByGroupId(groupId);
    }

    @Override
    public ImGroupAnnouncement getLatestAnnouncement(Long groupId, Long userId) {
        // 验证用户是否为群组成员
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(groupId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        return announcementMapper.selectLatestByGroupId(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAnnouncement(Long announcementId, String content, Long userId) {
        ImGroupAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有公告发送者或群主可以编辑
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(announcement.getGroupId(), userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String role = member.getRole();
        boolean isOwner = ROLE_OWNER.equals(role);
        boolean isAdmin = ROLE_ADMIN.equals(role);
        boolean isSender = announcement.getSenderId().equals(userId);

        if (!isOwner && !isAdmin && !isSender) {
            BusinessExceptionHelper.throwOnlyOwnerAdminOrSenderCanEditAnnouncement();
        }

        // 更新公告
        announcement.setContent(content);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnouncement(Long announcementId, Long userId) {
        ImGroupAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有公告发送者或群主可以删除
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(announcement.getGroupId(), userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String role = member.getRole();
        boolean isOwner = ROLE_OWNER.equals(role);
        boolean isAdmin = ROLE_ADMIN.equals(role);
        boolean isSender = announcement.getSenderId().equals(userId);

        if (!isOwner && !isAdmin && !isSender) {
            BusinessExceptionHelper.throwNoPermission("只有群主、管理员或发送者可以删除公告");
        }

        announcementMapper.deleteById(announcementId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recallAnnouncement(Long announcementId, Long userId) {
        ImGroupAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有公告发送者或群主可以撤回
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(announcement.getGroupId(), userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String role = member.getRole();
        boolean isOwner = ROLE_OWNER.equals(role);
        boolean isSender = announcement.getSenderId().equals(userId);

        if (!isOwner && !isSender) {
            BusinessExceptionHelper.throwOnlyOwnerOrSenderCanRecallAnnouncement();
        }

        // 撤回公告
        announcement.setStatus(ANNOUNCEMENT_STATUS_RECALLED);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setPinned(Long announcementId, Integer isPinned, Long userId) {
        ImGroupAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有群主和管理员可以置顶/取消置顶
        ImGroupMember member = groupMemberMapper.selectImGroupMemberByGroupIdAndUserId(announcement.getGroupId(), userId);
        if (member == null) {
            BusinessExceptionHelper.throwNotGroupMember();
        }

        String role = member.getRole();
        if (!ROLE_OWNER.equals(role) && !ROLE_ADMIN.equals(role)) {
            BusinessExceptionHelper.throwOnlyOwnerOrAdminCanPinAnnouncement();
        }

        announcement.setIsPinned(isPinned);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanupExpiredAnnouncements() {
        List<ImGroupAnnouncement> expiredAnnouncements = announcementMapper.selectExpiredAnnouncements(LocalDateTime.now());
        int count = 0;
        for (ImGroupAnnouncement announcement : expiredAnnouncements) {
            announcement.setStatus(ANNOUNCEMENT_STATUS_RECALLED); // 标记为已撤回
            announcement.setUpdateTime(LocalDateTime.now());
            announcementMapper.updateById(announcement);
            count++;
        }
        return count;
    }
}
