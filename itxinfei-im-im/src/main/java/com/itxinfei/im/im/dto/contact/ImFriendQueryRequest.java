package com.itxinfei.im.im.dto.contact;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.dto.BasePageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 好友查询请求
 *
 * @author itxinfei（心飞为你飞）
 */
@EqualsAndHashCode(callSuper = false)
@Data
public class ImFriendQueryRequest extends BasePageRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 好友名称（模糊查询）
     */
    private String name;

    /**
     * 好友分组
     */
    private String groupName;

    /**
     * 状态（NORMAL正常 BLOCKED已拉黑）
     */
    private String status;
}
