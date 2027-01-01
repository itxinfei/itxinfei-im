package com.itxinfei.im.im.vo.contact;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 联系人分组视图对象
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImContactGroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 分组名称
     */
    private String groupName;

    /**
     * 分组数量
     */
    private Integer count;

    /**
     * 好友列表
     */
    private List<ImFriendVO> friends;
}
