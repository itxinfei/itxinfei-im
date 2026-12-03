package com.itxinfei.xfim.im.dto.message;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 编辑消息请求
 */
@Data

public class MessageEditRequest implements Serializable {

    /**
     * 消息ID（兼容旧前端保留，实际以路径参数为准，可不传）
     */
    private Long messageId;

    @NotBlank(message = "新内容不能为空")
    
    private String newContent;
}

