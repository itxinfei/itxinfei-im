package com.itxinfei.xfim.im.dto.file;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 分片合并请求DTO
 *
 * @author itxinfei
 */
@Data

public class ImFileChunkMergeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotBlank(message = "上传ID不能为空")
    private String uploadId;

    
    private String fileMd5;
}

