package com.itxinfei.im.im.dto.conversation;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 群聊会话创建请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImGroupConversationCreateRequest {

    /**
     * 群组名称
     */
    @NotBlank(message = "群组名称不能为空")
    private String groupName;

    /**
     * 群组头像
     */
    private String groupAvatar;

    /**
     * 群组成员ID列表
     */
    @NotNull(message = "群组成员不能为空")
    private List<Long> memberIds;
}