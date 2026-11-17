package com.itxinfei.im.vo.workreport;

import com.itxinfei.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 工作日志点赞用户VO
 */
@Data

public class WorkReportLikeUserVO implements Serializable {

    
    private Long userId;

    
    private String userName;

    
    private String userAvatar;
}

