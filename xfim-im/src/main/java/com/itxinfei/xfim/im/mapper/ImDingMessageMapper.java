package com.itxinfei.xfim.im.mapper;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfim.im.domain.ImDingMessage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * DING消息Mapper
 */
public interface ImDingMessageMapper extends BaseMapper<ImDingMessage> {

    /**
     * 查询用户接收的DING消息列表
     */
    @Select("SELECT DISTINCT d.*, u.nick_name as senderName, u.avatar as senderAvatar, " +
            "CASE WHEN r.read_time IS NULL THEN 0 ELSE 1 END as is_read, r.confirmed as confirmed " +
            "FROM im_ding_message d " +
            "INNER JOIN im_ding_receipt r ON d.id = r.ding_id " +
            "LEFT JOIN sys_user u ON d.sender_id = u.user_id " +
            "WHERE r.receiver_id = #{userId} " +
            "ORDER BY d.send_time DESC")
    List<ImDingMessage> selectUserDingList(@Param("userId") Long userId);

    /**
     * 查询用户发送的DING消息列表
     */
    @Select("SELECT d.*, u.nick_name as senderName, u.avatar as senderAvatar " +
            "FROM im_ding_message d " +
            "LEFT JOIN sys_user u ON d.sender_id = u.user_id " +
            "WHERE d.sender_id = #{userId} " +
            "ORDER BY d.send_time DESC")
    List<ImDingMessage> selectSentDingList(@Param("userId") Long userId);

    /**
     * 原子递增已读计数
     *
     * @param id DING消息ID
     * @return 更新行数
     */
    @org.apache.ibatis.annotations.Update("UPDATE im_ding_message SET read_count = read_count + 1 WHERE id = #{id}")
    int incrementReadCount(@Param("id") Long id);
}
