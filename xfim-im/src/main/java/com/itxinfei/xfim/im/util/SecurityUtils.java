package com.itxinfei.xfim.im.util;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import java.util.Set;
import com.itxinfei.xfim.common.core.domain.model.LoginUser;

/**
 * IM 侧安全工具适配层
 * <p>
 * 认证体系已统一到若依（TokenService + Redis + JWT），此类仅保留旧 IM 代码中的方法名，
 * 便于平滑迁移；待 P2.3 用户域适配完成后逐步下线，调用方改为若依 SecurityUtils。
 *
 * @author itxinfei
 */
public class SecurityUtils
{
    /** 旧 IM 角色：普通用户 */
    private static final String ROLE_USER = "USER";
    /** 旧 IM 角色：管理员 */
    private static final String ROLE_ADMIN = "ADMIN";
    /** 若依超级管理员角色标识 */
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    private SecurityUtils()
    {
    }

    /**
     * 获取当前登录用户ID
     *
     * @return 用户ID，未登录返回 null
     */
    public static Long getLoginUserId()
    {
        return com.itxinfei.xfim.common.utils.SecurityUtils.getUserId();
    }

    /**
     * 获取当前登录用户角色（旧 IM 语义：USER / ADMIN / SUPER_ADMIN）
     *
     * @return 角色标识，未登录返回 null
     */
    public static String getLoginUserRole()
    {
        LoginUser loginUser = com.itxinfei.xfim.common.utils.SecurityUtils.getLoginUser();
        if (loginUser == null || loginUser.getUser() == null || loginUser.getUser().getRoles() == null)
        {
            return null;
        }
        Set<String> roleKeys = new java.util.HashSet<>();
        loginUser.getUser().getRoles().forEach(role -> roleKeys.add(role.getRoleKey()));
        if (roleKeys.contains("admin"))
        {
            return ROLE_ADMIN;
        }
        if (roleKeys.contains(ROLE_SUPER_ADMIN))
        {
            return ROLE_SUPER_ADMIN;
        }
        return ROLE_USER;
    }
}
