package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.domain.ImGroup;
import com.itxinfei.xfim.im.dto.group.ImGroupCreateRequest;
import com.itxinfei.xfim.im.dto.group.ImGroupQueryRequest;
import com.itxinfei.xfim.im.dto.group.ImGroupUpdateRequest;
import com.itxinfei.xfim.im.vo.group.ImGroupMemberVO;
import com.itxinfei.xfim.im.vo.group.ImGroupVO;

import java.util.List;

/**
 * 群组服务接口
 *
 * @author itxinfei
 */
public interface ImGroupService {

    /**
     * 创建群组
     *
     * @param request 创建请求
     * @param userId 当前用户ID
     * @return 群组ID
     */
    Long createGroup(ImGroupCreateRequest request, Long userId);

    /**
     * 更新群组信息
     *
     * @param groupId 群组ID
     * @param request 更新请求
     * @param userId 当前用户ID
     */
    void updateGroup(Long groupId, ImGroupUpdateRequest request, Long userId);

    /**
     * 解散群组
     *
     * @param groupId 群组ID
     * @param userId 当前用户ID
     */
    void dismissGroup(Long groupId, Long userId);

    /**
     * 获取群组详情
     *
     * @param groupId 群组ID
     * @param userId 当前用户ID
     * @return 群组信息
     */
    ImGroupVO getGroupById(Long groupId, Long userId);

    /**
     * 获取用户的群组列表
     *
     * @param userId 用户ID
     * @return 群组列表
     */
    List<ImGroupVO> getUserGroups(Long userId);

    /**
     * 获取群组成员列表
     *
     * @param groupId 群组ID
     * @param userId 当前用户ID
     * @return 成员列表
     */
    List<ImGroupMemberVO> getGroupMembers(Long groupId, Long userId);

    /**
     * 添加群组成员
     *
     * @param groupId 群组ID
     * @param userIds 用户ID列表
     * @param operatorId 操作者ID
     */
    void addMembers(Long groupId, List<Long> userIds, Long operatorId);

    /**
     * 移除群组成员
     *
     * @param groupId 群组ID
     * @param userIds 用户ID列表
     * @param operatorId 操作者ID
     */
    void removeMembers(Long groupId, List<Long> userIds, Long operatorId);

    /**
     * 退出群组
     *
     * @param groupId 群组ID
     * @param userId 用户ID
     */
    void quitGroup(Long groupId, Long userId);

    /**
     * 设置管理员
     *
     * @param groupId 群组ID
     * @param userId 用户ID
     * @param isAdmin 是否为管理员
     * @param operatorId 操作者ID
     */
    void setAdmin(Long groupId, Long userId, Boolean isAdmin, Long operatorId);

    /**
     * 禁言/取消禁言成员
     *
     * @param groupId 群组ID
     * @param userId 用户ID
     * @param duration 禁言时长（分钟）
     * @param operatorId 操作者ID
     */
    void muteMember(Long groupId, Long userId, Long duration, Long operatorId);

    /**
     * 转让群主
     *
     * @param groupId 群组ID
     * @param newOwnerId 新群主用户ID
     * @param operatorId 操作者ID
     */
    void transferOwner(Long groupId, Long newOwnerId, Long operatorId);

    /**
     * 分页查询群组列表（管理员用）
     *
     * @param page 分页参数
     * @param keyword 搜索关键词
     * @return 群组分页列表
     */
    IPage<ImGroup> getGroupPage(Page<ImGroup> page, String keyword);

    /**
     * 根据ID获取群组（管理员用，无需用户上下文）
     *
     * @param groupId 群组ID
     * @return 群组信息
     */
    ImGroup getGroupByIdForAdmin(Long groupId);

    /**
     * 解散群组（管理员用）
     *
     * @param groupId 群组ID
     */
    void dissolveGroupForAdmin(Long groupId);

    /**
     * 更新群组信息（管理员用）
     *
     * @param group 群组实体
     */
    void updateGroupForAdmin(ImGroup group);

    /**
     * 统计有效群组数量（管理员用）
     *
     * @return 群组数量
     */
    long countActiveGroups();

    /**
     * 获取群组成员列表（管理员用，包含角色显示名）
     *
     * @param groupId 群组ID
     * @return 成员列表
     */
    java.util.List<java.util.Map<String, Object>> getGroupMembersForAdmin(Long groupId);

    /**
     * 移除单个群组成员（管理员用）
     *
     * @param groupId 群组ID
     * @param userId 用户ID
     */
    void removeGroupMemberForAdmin(Long groupId, Long userId);
}
