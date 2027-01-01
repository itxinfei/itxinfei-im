package com.itxinfei.im.im.dto.user;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 用户工作状态更新请求DTO
 * 用于更新：工作中、会议中、在线等状态
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImUserPresenceUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 工作状态字符串
     * 建议值：WORKING, BUSY, MEETING, LEAVE, ONLINE
     */
    @NotBlank(message = "状态内容不能为空")
    private String presenceStatus;
}
