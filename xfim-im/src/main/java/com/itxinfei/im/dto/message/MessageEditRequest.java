package com.itxinfei.im.dto.message;

import com.itxinfei.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 编辑消息请求
 */
@Data

public class MessageEditRequest implements Serializable {

    @NotNull(message = "消息ID不能为空")
    
    private Long messageId;

    @NotBlank(message = "新内容不能为空")
    
    private String newContent;
}

