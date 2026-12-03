package com.itxinfei.xfim.im.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImGroup;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会话Mapper接口
 *
 * 用于操作会话数据
 *
 * @author itxinfei
 */
@Mapper
public interface ImConversationMapper extends BaseMapper<ImConversation> {

    /**
     * 根据用户ID获取会话列表
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ImConversation> selectConversationsByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID获取会话列表（别名方法）
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ImConversation> selectByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID和目标ID获取会话
     *
     * @param userId 用户ID
     * @param targetId 目标ID
     * @return 会话
     */
    ImConversation selectConversationByUserIdAndTargetId(@Param("userId") Long userId, @Param("targetId") Long targetId);

    /**
     * 根据类型和目标ID获取会话
     *
     * @param type 会话类型
     * @param targetId 目标ID
     * @return 会话
     */
    ImConversation selectByTypeAndTarget(@Param("type") String type, @Param("targetId1") Long targetId1, @Param("targetId2") Long targetId2);

    /**
     * 按成员精确定位私聊会话（成员恰好两人且包含双方），避免 target_id 只存 minId 导致串会话
     *
     * @param type    会话类型（PRIVATE / SINGLE）
     * @param userId1 用户A
     * @param userId2 用户B
     * @return 会话；不存在返回 null
     */
    ImConversation selectPrivateConversationByMembers(@Param("type") String type,
                                                      @Param("userId1") Long userId1,
                                                      @Param("userId2") Long userId2);

    /**
     * 更新会话最后消息信息
     *
     * @param conversationId 会话ID
     * @param lastMessageId 最后消息ID
     * @param lastMessageTime 最后消息时间
     * @return 更新行数
     */
    int updateLastMessage(@Param("conversationId") Long conversationId,
                          @Param("lastMessageId") Long lastMessageId,
                          @Param("lastMessageTime") java.time.LocalDateTime lastMessageTime);

    /**
     * 搜索会话
     *
     * @param userId 用户ID
     * @param keyword 搜索关键词
     * @return 会话列表
     */
    List<ImConversation> searchConversations(@Param("userId") Long userId, @Param("keyword") String keyword);

    /**
     * 获取用户未读消息总数
     *
     * @param userId 用户ID
     * @return 未读消息总数
     */
    Integer getTotalUnreadCount(@Param("userId") Long userId);

    /**
     * 查询会话列表
     *
     * @param imConversation 查询条件
     * @return 会话列表
     */
    List<ImConversation> selectImConversationList(ImConversation imConversation);

    // ==================== 优化的批量查询方法（修复N+1问题） ====================

    /**
     * 批量获取用户的会话（带成员信息）- 优化版本
     * 一次性获取会话和成员信息，避免N+1查询
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<com.itxinfei.xfim.im.vo.conversation.ImConversationVO> selectUserConversationsWithMembers(@Param("userId") Long userId);

    /**
     * 批量获取会话的最后消息
     * 一次性获取多个会话的最后消息，避免N+1查询
     *
     * @param conversationIds 会话ID列表
     * @return 最后消息列表
     */
    List<ImMessage> selectLastMessagesByConversationIds(@Param("conversationIds") List<Long> conversationIds);

    /**
     * 批量获取用户信息
     *
     * @param userIds 用户ID列表
     * @return 用户列表
     */
    List<SysUser> selectUsersByIds(@Param("userIds") List<Long> userIds);

    /**
     * 批量获取群组信息
     *
     * @param groupIds 群组ID列表
     * @return 群组列表
     */
    List<ImGroup> selectGroupsByIds(@Param("groupIds") List<Long> groupIds);

    /**
     * 统计用户会话数量
     *
     * @param userId 用户ID
     * @return 会话数量
     */
    @org.apache.ibatis.annotations.Select("SELECT COUNT(*) FROM im_conversation_member WHERE user_id = #{userId} AND is_deleted = 0")
    int countByUserId(@Param("userId") Long userId);
}