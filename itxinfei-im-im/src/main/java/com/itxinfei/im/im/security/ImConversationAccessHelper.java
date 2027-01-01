package com.itxinfei.im.im.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.im.im.domain.ImConversationMember;
import com.itxinfei.im.im.mapper.ImConversationMemberMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 会话访问范围辅助：把「当前用户参与的会话」收成一份白名单，
 * 供全局搜索、消息检索等需要跨会话查询的入口做数据隔离。
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class ImConversationAccessHelper {

    private final ImConversationMemberMapper memberMapper;

    public ImConversationAccessHelper(ImConversationMemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    /**
     * 返回用户参与的会话 id 列表（去重）；用户为空时返回空列表
     */
    public List<Long> conversationIdsOf(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<ImConversationMember> members = memberMapper.selectList(
                Wrappers.<ImConversationMember>lambdaQuery()
                        .select(ImConversationMember::getConversationId)
                        .eq(ImConversationMember::getUserId, userId));
        Set<Long> ids = new LinkedHashSet<>();
        for (ImConversationMember member : members) {
            if (member.getConversationId() != null) {
                ids.add(member.getConversationId());
            }
        }
        return new ArrayList<>(ids);
    }

    /**
     * 是否属于该会话
     */
    public boolean isMember(Long userId, Long conversationId) {
        if (userId == null || conversationId == null) {
            return false;
        }
        ImConversationMember member = memberMapper.selectActiveByConversationIdAndUserId(conversationId, userId);
        return member != null;
    }
}
