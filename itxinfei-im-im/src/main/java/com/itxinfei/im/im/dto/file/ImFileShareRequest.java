package com.itxinfei.im.im.dto.file;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 文件分享请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImFileShareRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotNull(message = "文件ID不能为空")
    private Long fileId;

    
    @NotBlank(message = "接收者不能为空")
    private String receiverIds;

    
    private Integer permission = 1;

    
    private String accessPassword;

    
    private Integer allowDownload = 1;

    
    private Integer allowPreview = 1;

    
    private Integer expireDays = 0;
}

