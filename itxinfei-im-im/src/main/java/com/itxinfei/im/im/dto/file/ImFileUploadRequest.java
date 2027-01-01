package com.itxinfei.im.im.dto.file;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 文件上传请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImFileUploadRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    private String fileName;

    
    private Long fileSize;

    
    private String fileType;

    
    private String fileExtension;

    
    private Boolean compress;
}

