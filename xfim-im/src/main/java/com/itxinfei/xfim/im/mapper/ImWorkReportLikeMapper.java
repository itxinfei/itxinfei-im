package com.itxinfei.xfim.im.mapper;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfim.im.domain.ImWorkReportLike;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 工作日志点赞Mapper
 */
public interface ImWorkReportLikeMapper extends BaseMapper<ImWorkReportLike> {

    /**
     * 查询日志的点赞列表（带用户信息）
     */
    @Select("SELECT l.*, u.nick_name as userName, u.avatar as userAvatar " +
            "FROM im_work_report_like l " +
            "LEFT JOIN sys_user u ON l.user_id = u.user_id " +
            "WHERE l.report_id = #{reportId} " +
            "ORDER BY l.create_time DESC")
    List<ImWorkReportLike> selectByReportId(@Param("reportId") Long reportId);

    /**
     * 统计日志的点赞数
     */
    @Select("SELECT COUNT(*) FROM im_work_report_like WHERE report_id = #{reportId}")
    Integer countByReportId(@Param("reportId") Long reportId);

    /**
     * 检查用户是否已点赞
     */
    @Select("SELECT * FROM im_work_report_like WHERE report_id = #{reportId} AND user_id = #{userId}")
    ImWorkReportLike selectByReportAndUser(@Param("reportId") Long reportId, @Param("userId") Long userId);
}
