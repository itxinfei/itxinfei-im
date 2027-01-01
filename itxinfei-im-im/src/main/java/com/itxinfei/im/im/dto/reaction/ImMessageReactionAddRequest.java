package com.itxinfei.im.im.dto.reaction;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 消息反应添加请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImMessageReactionAddRequest {

    /** 消息ID */
    @NotNull(message = "消息ID不能为空")
    private Long messageId;

    /** 反应类型：EMOJI表情 LIKE点赞 CLAP拍手 HEART爱心 */
    private String reactionType;

    /** emoji表情字符（如：👍❤️😂🎉） */
    @NotBlank(message = "表情不能为空")
    private String emoji;
}
