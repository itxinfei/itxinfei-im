package com.itxinfei.im.im.dto.contact;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 好友更新请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImFriendUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 备注
     */
    @Size(max = 50, message = "备注长度不能超过50个字符")
    private String remark;

    /**
     * 好友分组
     */
    @Size(max = 20, message = "分组名称长度不能超过20个字符")
    private String groupName;
}
