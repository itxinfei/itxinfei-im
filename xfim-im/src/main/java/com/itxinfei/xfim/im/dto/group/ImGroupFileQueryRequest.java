package com.itxinfei.xfim.im.dto.group;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 群组文件查询请求DTO
 *
 * @author itxinfei
 */
@Data

public class ImGroupFileQueryRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    private Long groupId;

    
    private String category;

    
    private String fileType;

    
    private Long uploaderId;

    
    private String keyword;

    
    private Integer pageNum = 1;

    
    private Integer pageSize = 20;
}

