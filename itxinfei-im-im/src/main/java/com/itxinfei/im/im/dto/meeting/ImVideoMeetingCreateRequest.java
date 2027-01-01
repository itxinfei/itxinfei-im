package com.itxinfei.im.im.dto.meeting;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 视频会议创建请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImVideoMeetingCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 会议标题
     */
    @NotBlank(message = "会议标题不能为空")
    
    private String title;

    /**
     * 会议描述
     */
    
    private String description;

    /**
     * 会议类型：MEETING会议, WEBINAR网络研讨会
     */
    
    private String meetingType;

    /**
     * 预定开始时间
     */
    
    private LocalDateTime scheduledStartTime;

    /**
     * 预定结束时间
     */
    
    private LocalDateTime scheduledEndTime;

    /**
     * 会议时长（分钟）
     */
    
    private Integer duration;

    /**
     * 最大参与人数
     */
    
    private Integer maxParticipants;

    /**
     * 是否需要密码
     */
    
    private Boolean requirePassword;

    /**
     * 会议密码
     */
    
    private String meetingPassword;

    /**
     * 是否开启入会静音
     */
    
    private Boolean muteOnJoin;

    /**
     * 是否允许屏幕共享
     */
    
    private Boolean allowScreenShare;

    /**
     * 是否允许录制
     */
    
    private Boolean allowRecord;

    /**
     * 被邀请的用户ID列表
     */
    
    private java.util.List<Long> invitedUserIds;
}

