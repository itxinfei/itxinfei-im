package com.itxinfei.im.im.service;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import java.util.Map;

/**
 * 系统配置服务接口
 * 提供系统级别的配置管理，如消息撤回时间限制等
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImSystemConfigService {

    /**
     * 获取消息撤回时间限制（分钟）
     *
     * @return 撤回时间限制（分钟）
     */
    Integer getMessageRecallTimeLimit();

    /**
     * 设置消息撤回时间限制（分钟）
     *
     * @param minutes 时间限制（分钟）
     */
    void setMessageRecallTimeLimit(Integer minutes);

    /**
     * 获取所有系统配置
     *
     * @return 配置Map
     */
    Map<String, Object> getAllSystemConfigs();

    /**
     * 更新系统配置
     *
     * @param configKey   配置键
     * @param configValue 配置值
     */
    void updateSystemConfig(String configKey, Object configValue);

    /**
     * 检查配置是否需要 SUPER_ADMIN 权限
     *
     * @param configKey 配置键
     * @return true 表示需要 SUPER_ADMIN 权限
     */
    boolean requiresSuperAdmin(String configKey);
}
