package com.itxinfei.xfim.im.mapper;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfim.im.domain.ImMessageMention;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息@提及Mapper接口
 *
 * @author itxinfei
 */
@Mapper
public interface ImMessageMentionMapper extends BaseMapper<ImMessageMention> {

    /**
     * 查询消息的所有@提及
     *
     * @param messageId 消息ID
     * @return @提及列表
     */
    List<ImMessageMention> selectMentionsByMessageId(@Param("messageId") Long messageId);

    /**
     * 查询用户收到的未读@提及
     *
     * @param userId 用户ID
     * @return 未读@提及列表
     */
    List<ImMessageMention> selectUnreadMentions(@Param("userId") Long userId);

    /**
     * 查询用户收到的@提及数量
     *
     * @param userId 用户ID
     * @return 数量
     */
    int countUnreadMentions(@Param("userId") Long userId);

    /**
     * 标记@提及为已读
     *
     * @param messageId 消息ID
     * @param userId 用户ID
     * @return 更新行数
     */
    int markAsRead(@Param("messageId") Long messageId, @Param("userId") Long userId);

    /**
     * 批量标记@提及为已读（只处理属于指定用户的记录）
     *
     * @param mentionIds 提及ID列表
     * @param userId     当前用户ID
     * @return 更新行数
     */
    int batchMarkAsReadOwned(@Param("mentionIds") List<Long> mentionIds, @Param("userId") Long userId);

    /**
     * 查询用户未读@提及的聚合明细（联表消息、发送人、会话），供「@我」列表直接渲染
     *
     * @param userId 用户ID
     * @param limit  返回条数上限
     * @return 聚合明细
     */
    List<com.itxinfei.xfim.im.vo.mention.ImMentionItemVO> selectUnreadMentionItems(@Param("userId") Long userId,
                                                                             @Param("limit") int limit);

    /**
     * 查询用户未读@提及所在的会话ID列表
     *
     * @param userId 用户ID
     * @return 会话ID列表
     */
    List<Long> selectUnreadMentionConversationIds(@Param("userId") Long userId);

    /**
     * 将会话中用户的所有@提及标记为已读
     *
     * @param conversationId 会话ID
     * @param userId 用户ID
     * @return 更新行数
     */
    int markAsReadByConversation(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    /**
     * 查询会话中的@提及
     *
     * @param conversationId 会话ID
     * @param userId 用户ID
     * @return @提及列表
     */
    List<ImMessageMention> selectMentionsByConversation(@Param("conversationId") Long conversationId,
                                                        @Param("userId") Long userId);
}
