package com.itxinfei.im.im.dto.groupbot;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 更新群机器人请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class BotUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机器人ID */
    
    @NotNull(message = "机器人ID不能为空")
    private Long botId;

    /** 机器人名称 */
    
    private String botName;

    /** 机器人头像 */
    
    private String avatar;

    /** 机器人描述 */
    
    private String description;

    /**
     * 是否启用
     * 0：禁用
     * 1：启用
     */
    
    private Integer isEnabled;
}

