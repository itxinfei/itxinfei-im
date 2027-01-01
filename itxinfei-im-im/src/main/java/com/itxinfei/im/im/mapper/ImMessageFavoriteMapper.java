package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.im.domain.ImMessageFavorite;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 消息收藏Mapper
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImMessageFavoriteMapper extends BaseMapper<ImMessageFavorite> {

    /**
     * 查询用户收藏的消息列表（带消息详情）
     *
     * <p>只返回未被标记删除的消息：删除后消息应在所有入口不可见，收藏夹不能成为绕过入口。
     * 撤回消息的 content 已在撤回时改成占位密文，这里解出来即「[消息已撤回]」。</p>
     *
     * @param userId 用户ID
     * @return 收藏消息列表
     */
    @Select("SELECT f.*, m.content as messageContent, m.sender_id as senderId, " +
            "m.create_time as messageTime, m.message_type as messageType, " +
            "u.nick_name as senderName, u.avatar as senderAvatar " +
            "FROM im_message_favorite f " +
            "INNER JOIN im_message m ON f.message_id = m.id AND m.is_deleted = 0 " +
            "LEFT JOIN sys_user u ON m.sender_id = u.user_id " +
            "WHERE f.user_id = #{userId} " +
            "ORDER BY f.create_time DESC")
    List<ImMessageFavorite> selectFavoriteListWithMessage(@Param("userId") Long userId);

    /**
     * 检查用户是否已收藏某消息
     *
     * @param userId    用户ID
     * @param messageId 消息ID
     * @return 收藏记录，如果未收藏则返回null
     */
    @Select("SELECT * FROM im_message_favorite WHERE user_id = #{userId} AND message_id = #{messageId} LIMIT 1")
    ImMessageFavorite selectByUserAndMessage(@Param("userId") Long userId, @Param("messageId") Long messageId);
}
