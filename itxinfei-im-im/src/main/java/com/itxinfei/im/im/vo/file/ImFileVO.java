package com.itxinfei.im.im.vo.file;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 文件信息VO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImFileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    
    private Long fileId;

    
    private String fileName;

    
    private Long fileSize;

    
    private String fileType;

    
    private String fileExtension;

    
    private String filePath;

    
    private String fileUrl;

    /** 缩略图访问地址（图片类才有，同样为预签名地址） */
    private String thumbUrl;

    /** 状态：ACTIVE / UPLOADING / DELETED */
    private String status;

    
    private Long uploaderId;

    
    private String uploaderName;

    
    private String uploadTime;

    
    private Integer downloadCount;

    
    private Boolean deleted;
}

