package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.im.domain.ImGroupMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 群组成员Mapper接口
 *
 * @author itxinfei（心飞为你飞）
 */
@Mapper
public interface ImGroupMemberMapper extends BaseMapper<ImGroupMember> {

    /**
     * 查询群组成员
     *
     * @param id 群组成员ID
     * @return 群组成员
     */
    ImGroupMember selectImGroupMemberById(Long id);

    /**
     * 查询群组成员列表
     *
     * @param imGroupMember 群组成员
     * @return 群组成员集合
     */
    List<ImGroupMember> selectImGroupMemberList(ImGroupMember imGroupMember);

    /**
     * 新增群组成员
     *
     * @param imGroupMember 群组成员
     * @return 结果
     */
    int insertImGroupMember(ImGroupMember imGroupMember);

    /**
     * 修改群组成员
     *
     * @param imGroupMember 群组成员
     * @return 结果
     */
    int updateImGroupMember(ImGroupMember imGroupMember);

    /**
     * 设置禁言状态与到期时间（固定 SET，保证两者同步落库）
     *
     * @param groupId      群ID
     * @param userId       成员ID
     * @param isMuted      1=禁言 0=正常
     * @param muteEndTime  禁言结束时间
     * @return 更新行数
     */
    int updateMuteState(@Param("groupId") Long groupId, @Param("userId") Long userId,
                        @Param("isMuted") Integer isMuted, @Param("muteEndTime") java.time.LocalDateTime muteEndTime);

    /**
     * 解除禁言（把 is_muted 归零并把 mute_end_time 置回 NULL）
     *
     * @param groupId 群ID
     * @param userId  成员ID
     * @return 更新行数
     */
    int clearMute(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /**
     * 删除群组成员
     *
     * @param id 群组成员ID
     * @return 结果
     */
    int deleteImGroupMemberById(Long id);

    /**
     * 批量删除群组成员
     *
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    int deleteImGroupMemberByIds(Long[] ids);

    /**
     * 根据群组ID查询群组成员列表
     *
     * @param groupId 群组ID
     * @return 群组成员集合
     */
    List<ImGroupMember> selectImGroupMemberListByGroupId(Long groupId);

    /**
     * 根据群组ID和用户ID查询群组成员（只返回未删除的成员，用于判权）
     *
     * @param groupId 群组ID
     * @param userId  用户ID
     * @return 群组成员
     */
    ImGroupMember selectImGroupMemberByGroupIdAndUserId(Long groupId, Long userId);

    /**
     * 根据群组ID和用户ID查询群组成员（含已标记删除的记录，仅用于重新入群时复活）
     *
     * @param groupId 群组ID
     * @param userId  用户ID
     * @return 群组成员
     */
    ImGroupMember selectImGroupMemberByGroupIdAndUserIdAny(Long groupId, Long userId);

    /**
     * 按主键软删除成员（标记 is_deleted=1，保留记录留痕）
     *
     * @param id 群成员记录ID
     * @return 更新行数
     */
    int deleteImGroupMemberSoftById(Long id);

    /**
     * 按群组+用户软删除成员
     *
     * @param groupId 群组ID
     * @param userId  用户ID
     * @return 更新行数
     */
    int deleteImGroupMemberSoftByGroupIdAndUserId(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /**
     * 重新入群：复活被标记删除的成员记录
     *
     * @param id       群成员记录ID
     * @param role     恢复后的角色
     * @param nickname 群昵称（可空）
     * @return 更新行数
     */
    int restoreImGroupMember(@Param("id") Long id, @Param("role") String role, @Param("nickname") String nickname);

    /**
     * 按群组ID批量软删除成员（解散群时使用，保留记录留痕）
     *
     * @param groupIds 群组ID列表
     * @return 更新行数
     */
    int deleteImGroupMemberSoftByGroupIds(@Param("groupIds") List<Long> groupIds);

    /**
     * 批量删除群组成员（根据群组ID）
     *
     * @param groupIds 群组ID数组
     * @return 结果
     */
    int deleteImGroupMemberByGroupIds(Long[] groupIds);

    /**
     * 统计群组成员数量
     *
     * @param groupId 群组ID
     * @return 成员数量
     */
    Integer countMembersByGroupId(@Param("groupId") Long groupId);

    /**
     * 查询群组成员列表（带用户信息）
     *
     * @param groupId 群组ID
     * @return 成员列表
     */
    List<Map<String, Object>> selectMembersByGroupId(@Param("groupId") Long groupId);

    /**
     * 根据群组ID和用户ID删除成员
     *
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 结果
     */
    int deleteByGroupIdAndUserId(@Param("groupId") Long groupId, @Param("userId") Long userId);

    /**
     * 批量删除群组成员（根据群组ID列表）
     *
     * @param groupIds 群组ID列表
     * @return 结果
     */
    int deleteByGroupIds(@Param("groupIds") List<Long> groupIds);

    /**
     * 批量插入群组成员
     *
     * @param members 成员列表
     * @return 插入行数
     */
    int batchInsert(@Param("list") List<ImGroupMember> members);
}
