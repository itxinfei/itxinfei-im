package com.itxinfei.im.im.dto.group;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 群组文件上传请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImGroupFileUploadRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotNull(message = "群组ID不能为空")
    private Long groupId;

    
    @NotNull(message = "文件ID不能为空")
    private Long fileId;

    
    private String fileName;

    
    private String category = "default";

    
    private String permission = "ALL";
}

