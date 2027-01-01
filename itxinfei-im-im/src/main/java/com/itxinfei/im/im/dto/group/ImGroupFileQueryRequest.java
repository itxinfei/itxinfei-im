package com.itxinfei.im.im.dto.group;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 群组文件查询请求DTO
 *
 * @author itxinfei（心飞为你飞）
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

