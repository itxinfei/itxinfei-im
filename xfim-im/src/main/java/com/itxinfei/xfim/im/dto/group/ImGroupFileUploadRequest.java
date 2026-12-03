package com.itxinfei.xfim.im.dto.group;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 群组文件上传请求DTO
 *
 * @author itxinfei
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

