package com.itxinfei.im.im.dto.meeting;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会议室查询请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@EqualsAndHashCode(callSuper = true)

public class ImMeetingRoomQueryRequest extends PageRequest {

    
    private String keyword;

    
    private Long departmentId;

    
    private Integer minCapacity;

    
    private Integer floor;

    
    private String status;

    
    private Boolean hasProjector;

    
    private Boolean hasWhiteboard;

    
    private Boolean hasVideoConf;

    
    private String orderBy = "createTime";

    
    private String orderDirection = "desc";
}

