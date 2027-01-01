package com.itxinfei.im.im.dto.contact;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 添加好友请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImFriendAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 目标用户ID
     */
    @NotNull(message = "目标用户ID不能为空")
    private Long targetUserId;

    /**
     * 申请消息
     */
    @Size(max = 200, message = "申请消息长度不能超过200个字符")
    private String message;

    /**
     * 好友分组
     */
    @Size(max = 20, message = "分组名称长度不能超过20个字符")
    private String groupName;
}
