package com.itxinfei.im.im.dto.announcement;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公告更新请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImAnnouncementUpdateRequest {

    
    private Long id;

    
    private String title;

    
    private String content;

    
    private Integer priority;

    
    private LocalDateTime expiryTime;

    
    private Boolean isPinned;

    
    private Boolean allowComment;

    
    private String remark;
}

