package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.im.domain.ImAttendanceShift;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 考勤班次Mapper
 *
 * @author itxinfei（心飞为你飞）
 */
@Mapper
public interface ImAttendanceShiftMapper extends BaseMapper<ImAttendanceShift> {

    /**
     * 查询考勤组的班次列表
     *
     * @param groupId 考勤组ID
     * @return 班次列表
     */
    List<ImAttendanceShift> selectByGroupId(@Param("groupId") Long groupId);
}
