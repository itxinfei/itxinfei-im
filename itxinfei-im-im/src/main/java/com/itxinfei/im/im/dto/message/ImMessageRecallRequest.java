package com.itxinfei.im.im.dto.message;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 消息撤回请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImMessageRecallRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotNull(message = "消息ID不能为空")
    private Long messageId;
}

