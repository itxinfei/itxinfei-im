package com.itxinfei.xfim.im.dto.message;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 消息转发请求DTO
 *
 * @author itxinfei
 */
@Data

public class ImMessageForwardRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotNull(message = "消息ID不能为空")
    private Long messageId;

    
    private Long toConversationId;

    
    private Long toUserId;

    
    private String content;
}

