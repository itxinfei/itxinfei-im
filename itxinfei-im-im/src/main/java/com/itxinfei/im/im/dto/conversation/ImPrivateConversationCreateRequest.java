package com.itxinfei.im.im.dto.conversation;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 私聊会话创建请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImPrivateConversationCreateRequest {

    /**
     * 对方用户ID
     */
    @NotNull(message = "对方用户ID不能为空")
    private Long peerUserId;
}