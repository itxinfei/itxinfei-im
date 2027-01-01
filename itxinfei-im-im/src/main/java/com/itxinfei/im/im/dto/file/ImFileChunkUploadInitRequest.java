package com.itxinfei.im.im.dto.file;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 分片上传初始化请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImFileChunkUploadInitRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotBlank(message = "文件名不能为空")
    private String fileName;

    
    @NotNull(message = "文件大小不能为空")
    private Long fileSize;

    
    private String fileMd5;

    
    @Min(value = 102400, message = "分片大小不能小于100KB")
    private Integer chunkSize = 5242880; // 默认5MB

    
    private String fileType;

    
    private Long conversationId;

    /** 续传用：已存在但未完成的上传任务ID，传入后只返回缺失分片的地址 */
    private String resumeUploadId;
}

