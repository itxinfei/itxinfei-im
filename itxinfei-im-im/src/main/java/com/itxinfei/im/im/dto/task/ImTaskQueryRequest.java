package com.itxinfei.im.im.dto.task;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itxinfei.im.im.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 任务查询请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@EqualsAndHashCode(callSuper = true)

public class ImTaskQueryRequest extends PageRequest {

    
    private String keyword;

    
    private Long projectId;

    
    private Long creatorId;

    
    private Long assigneeId;

    
    private Long departmentId;

    
    private Integer priority;

    
    private String status;

    
    private String taskType;

    
    private Long parentId;

    
    private String tag;

    
    private LocalDate startDateBegin;

    
    private LocalDate startDateEnd;

    
    private LocalDate dueDateBegin;

    
    private LocalDate dueDateEnd;

    
    private Boolean overdueOnly = false;

    
    private Boolean myCreatedOnly = false;

    
    private Boolean myAssignedOnly = false;

    
    private Boolean myFollowedOnly = false;

    /**
     * 当前登录用户ID，由服务端注入用于限定可见范围，客户端传值无效
     */
    private Long ownerId;

    
    private String orderBy = "createTime";

    
    private String orderDirection = "DESC";
}

