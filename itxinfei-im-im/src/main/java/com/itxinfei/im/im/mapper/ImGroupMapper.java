package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.im.im.domain.ImGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 群组Mapper接口
 *
 * @author itxinfei（心飞为你飞）
 */
@Mapper
public interface ImGroupMapper extends BaseMapper<ImGroup> {

    /**
     * 查询群组
     *
     * @param id 群组ID
     * @return 群组
     */
    ImGroup selectImGroupById(Long id);

    /**
     * 查询群组列表
     *
     * @param imGroup 群组
     * @return 群组集合
     */
    List<ImGroup> selectImGroupList(ImGroup imGroup);

    /**
     * 新增群组
     *
     * @param imGroup 群组
     * @return 结果
     */
    int insertImGroup(ImGroup imGroup);

    /**
     * 修改群组
     *
     * @param imGroup 群组
     * @return 结果
     */
    int updateImGroup(ImGroup imGroup);

    /**
     * 回写群与会话的关联
     *
     * @param groupId        群ID
     * @param conversationId 会话ID
     * @return 更新行数
     */
    int updateConversationId(@Param("groupId") Long groupId, @Param("conversationId") Long conversationId);

    /**
     * 按会话ID批量查询关联的群
     *
     * @param conversationIds 会话ID集合
     * @return 群列表
     */
    java.util.List<ImGroup> selectGroupsByConversationIds(@Param("conversationIds") java.util.List<Long> conversationIds);

    /**
     * 删除群组
     *
     * @param id 群组ID
     * @return 结果
     */
    int deleteImGroupById(Long id);

    /**
     * 批量删除群组
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    int deleteImGroupByIds(Long[] ids);

    /**
     * 根据群组ID列表删除群组成员
     *
     * @param groupIds 群组ID列表
     * @return 结果
     */
    int deleteImGroupMemberByGroupIds(Long[] groupIds);

    /**
     * 分页查询群组列表（管理员用）
     *
     * @param page 分页参数
     * @param keyword 搜索关键词
     * @return 群组分页列表
     */
    IPage<ImGroup> selectGroupPage(Page<ImGroup> page, @Param("keyword") String keyword);

    /**
     * 根据群组ID列表批量查询群组 - 用于N+1查询优化
     *
     * @param groupIds 群组ID列表
     * @return 群组列表
     */
    List<ImGroup> selectGroupsByIds(@Param("groupIds") List<Long> groupIds);

    /**
     * 原子增减群组成员数
     *
     * @param groupId 群组ID
     * @param delta 增量（正数增加，负数减少）
     * @return 更新行数
     */
    int adjustMemberCount(@Param("groupId") Long groupId, @Param("delta") int delta);
}
