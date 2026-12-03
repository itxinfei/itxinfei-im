package com.itxinfei.xfim.im.dto.message;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 标记消息已读请求
 */
@Data
public class MarkAsReadRequest implements Serializable {

    @NotNull(message = "会话ID不能为空")
    private Long conversationId;

    /**
     * 要标记的消息 id 列表。
     * 允许为空：只传 conversationId 表示"整会话已读"（进入会话即清红点）。
     * 之前这里挂了 @NotEmpty，@Valid 会在进 controller 前就拒掉整会话已读请求，
     * 导致前端点开会话永远消不掉未读数。
     */
    private List<Long> messageIds;
}
