package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.dto.conversation.ImConversationMemberUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.service.ImConversationMemberService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.conversation.ImConversationMemberVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 会话成员服务实现
 *
 * 用于管理用户与会话的关系，包括会话列表、未读消息数、置顶、免打扰等功能
 *
 * @author itxinfei
 */
@Service
public class ImConversationMemberServiceImpl implements ImConversationMemberService {

    private final ImConversationMemberMapper conversationMemberMapper;

    public ImConversationMemberServiceImpl(ImConversationMemberMapper conversationMemberMapper) {
        this.conversationMemberMapper = conversationMemberMapper;
    }

    @Override
    public List<ImConversationMemberVO> getConversationMemberList(Long userId) {
        List<ImConversationMemberVO> voList = new ArrayList<>();
        List<ImConversationMember> memberList = conversationMemberMapper.selectByUserId(userId);
        for (ImConversationMember member : memberList) {
            ImConversationMemberVO vo = new ImConversationMemberVO();
            BeanUtils.copyProperties(member, vo);
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public List<ImConversationMemberVO> getConversationMembers(Long conversationId, Long userId) {
        ImConversationMember self = conversationMemberMapper.selectActiveByConversationIdAndUserId(conversationId, userId);
        if (self == null) {
            BusinessExceptionHelper.throwNoPermission("不是该会话成员");
        }
        List<ImConversationMember> members = conversationMemberMapper.selectByConversationId(conversationId);
        List<ImConversationMemberVO> voList = new ArrayList<>(members.size());
        for (ImConversationMember member : members) {
            ImConversationMemberVO vo = new ImConversationMemberVO();
            BeanUtils.copyProperties(member, vo);
            vo.setUserNickname(member.getNickname());
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public ImConversationMemberVO getConversationMember(Long conversationId, Long userId) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        ImConversationMemberVO vo = new ImConversationMemberVO();
        BeanUtils.copyProperties(member, vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConversationMember(Long conversationId, Long userId, ImConversationMemberUpdateRequest request) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        if (request.getIsPinned() != null) {
            conversationMemberMapper.updatePinned(conversationId, userId, request.getIsPinned());
        }
        if (request.getIsMuted() != null) {
            conversationMemberMapper.updateMuted(conversationId, userId, request.getIsMuted());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversationMember(Long conversationId, Long userId) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        if (!member.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权删除该会话成员");
        }
        conversationMemberMapper.markAsDeleted(conversationId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearUnread(Long conversationId, Long userId) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        conversationMemberMapper.updateUnreadCount(conversationId, userId, 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void togglePin(Long conversationId, Long userId, Integer pinned) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        conversationMemberMapper.updatePinned(conversationId, userId, pinned);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleMute(Long conversationId, Long userId, Integer muted) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            throw new BusinessException("会话成员不存在");
        }
        conversationMemberMapper.updateMuted(conversationId, userId, muted);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementUnread(Long conversationId, Long userId, Integer increment) {
        // 先检查会话成员是否存在
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            throw new BusinessException("会话成员不存在");
        }
        // 使用原子操作避免竞态条件：正数用 incrementUnreadCount，负数用 decrementUnreadCount
        if (increment >= 0) {
            conversationMemberMapper.incrementUnreadCount(conversationId, userId, increment);
        } else {
            conversationMemberMapper.decrementUnreadCount(conversationId, userId, Math.abs(increment));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateLastReadMessageId(Long conversationId, Long userId, Long messageId) {
        ImConversationMember member = conversationMemberMapper.selectByConversationIdAndUserId(conversationId, userId);
        if (member == null) {
            BusinessExceptionHelper.throwConversationMemberNotFound();
        }
        conversationMemberMapper.updateLastReadMessageId(conversationId, userId, messageId);
    }
}
