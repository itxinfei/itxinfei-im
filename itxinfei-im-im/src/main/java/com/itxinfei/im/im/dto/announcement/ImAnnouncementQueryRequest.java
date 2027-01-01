package com.itxinfei.im.im.dto.announcement;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 公告查询请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@EqualsAndHashCode(callSuper = true)

public class ImAnnouncementQueryRequest extends PageRequest {

    
    private String keyword;

    
    private String announcementType;

    
    private Integer priority;

    
    private String status;

    
    private Long publisherId;

    
    private Long departmentId;

    /** 发布日期区间-起（格式：yyyy-MM-dd HH:mm:ss） */
    private String startDateBegin;

    /** 发布日期区间-止（格式：yyyy-MM-dd HH:mm:ss） */
    private String startDateEnd;

    /** 过期日期区间-起（格式：yyyy-MM-dd HH:mm:ss） */
    private String expiryDateBegin;

    /** 过期日期区间-止（格式：yyyy-MM-dd HH:mm:ss） */
    private String expiryDateEnd;

    
    private Boolean pinnedOnly = false;

    
    private Boolean activeOnly = true;

    
    private Boolean myPublishedOnly = false;

    
    private String orderBy = "publishTime";

    
    private String orderDirection = "DESC";
}

