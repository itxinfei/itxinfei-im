package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.domain.ImAttendanceGroup;
import com.itxinfei.xfim.im.domain.ImAttendanceGroupMember;
import com.itxinfei.xfim.im.domain.ImAttendanceSchedule;
import com.itxinfei.xfim.im.domain.ImAttendanceShift;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.attendance.ImAttendanceGroupCreateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImAttendanceGroupMapper;
import com.itxinfei.xfim.im.mapper.ImAttendanceGroupMemberMapper;
import com.itxinfei.xfim.im.mapper.ImAttendanceScheduleMapper;
import com.itxinfei.xfim.im.mapper.ImAttendanceShiftMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImAttendanceGroupService;

import static com.itxinfei.xfim.im.constant.SystemConstants.*;
import com.itxinfei.xfim.im.vo.attendance.ImAttendanceGroupVO;
import com.itxinfei.xfim.im.vo.attendance.ImAttendanceShiftVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 考勤组服务实现
 *
 * @author itxinfei
 */
@Service
public class ImAttendanceGroupServiceImpl implements ImAttendanceGroupService {

    private static final Logger logger = LoggerFactory.getLogger(ImAttendanceGroupServiceImpl.class);

    @Autowired
    private ImAttendanceGroupMapper attendanceGroupMapper;

    @Autowired
    private ImAttendanceGroupMemberMapper attendanceGroupMemberMapper;

    @Autowired
    private ImAttendanceShiftMapper attendanceShiftMapper;

    @Autowired
    private ImAttendanceScheduleMapper attendanceScheduleMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGroup(ImAttendanceGroupCreateRequest request, Long userId) {
        // 检查同名考勤组
        Long count = attendanceGroupMapper.selectCount(
                new LambdaQueryWrapper<ImAttendanceGroup>()
                        .eq(ImAttendanceGroup::getGroupName, request.getGroupName())
        );
        if (count > 0) {
            throw new BusinessException("考勤组名称已存在");
        }

        ImAttendanceGroup group = new ImAttendanceGroup();
        group.setGroupName(request.getGroupName());
        group.setManagerId(userId);
        group.setDescription(request.getDescription());
        group.setAttendanceType(request.getAttendanceType());
        group.setCheckMethod(request.getCheckMethod() != null ? request.getCheckMethod() : "LOCATION");
        group.setWorkStartTime(request.getWorkStartTime());
        group.setWorkEndTime(request.getWorkEndTime());
        group.setCheckInBefore(request.getCheckInBefore() != null ? request.getCheckInBefore() : ATTENDANCE_CHECK_IN_BEFORE_DEFAULT);
        group.setLateTolerance(request.getLateTolerance() != null ? request.getLateTolerance() : 0);
        group.setEarlyTolerance(request.getEarlyTolerance() != null ? request.getEarlyTolerance() : 0);
        group.setWorkDays(request.getWorkDays() != null ? request.getWorkDays() : "1,2,3,4,5");
        group.setNeedCheckIn(true);
        group.setAllowRemote(request.getAllowRemote() != null ? request.getAllowRemote() : false);
        group.setCheckRange(request.getCheckRange() != null ? request.getCheckRange() : ATTENDANCE_CHECK_RANGE_DEFAULT);
        group.setCheckLocation(request.getCheckLocation());
        group.setWifiSsid(request.getWifiSsid());
        group.setAutoAttendance(false);
        group.setStatus(STATUS_ACTIVE);
        group.setCreatorId(userId);
        group.setCreateTime(LocalDateTime.now());
        group.setUpdateTime(LocalDateTime.now());

        attendanceGroupMapper.insert(group);

        // 添加创建者为管理员
        if (request.getMemberIds() == null || !request.getMemberIds().contains(userId)) {
            ImAttendanceGroupMember adminMember = new ImAttendanceGroupMember();
            adminMember.setGroupId(group.getId());
            adminMember.setUserId(userId);
            SysUser creator = userMapper.selectImUserById(userId);
            adminMember.setUserName(creator != null ? creator.getNickName() : "");
            adminMember.setRole(ROLE_ADMIN);
            adminMember.setStatus(STATUS_ACTIVE);
            adminMember.setJoinTime(LocalDateTime.now());
            adminMember.setCreateTime(LocalDateTime.now());
            attendanceGroupMemberMapper.insert(adminMember);
        }

        // 添加成员
        if (request.getMemberIds() != null && !request.getMemberIds().isEmpty()) {
            addMembers(group.getId(), request.getMemberIds(), userId);
        }

        logger.info("创建考勤组成功: groupId={}, groupName={}", group.getId(), group.getGroupName());
        return group.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGroup(Long groupId, ImAttendanceGroupCreateRequest request, Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        group.setGroupName(request.getGroupName());
        group.setDescription(request.getDescription());
        group.setAttendanceType(request.getAttendanceType());
        group.setCheckMethod(request.getCheckMethod());
        group.setWorkStartTime(request.getWorkStartTime());
        group.setWorkEndTime(request.getWorkEndTime());
        group.setCheckInBefore(request.getCheckInBefore());
        group.setLateTolerance(request.getLateTolerance());
        group.setEarlyTolerance(request.getEarlyTolerance());
        group.setWorkDays(request.getWorkDays());
        group.setAllowRemote(request.getAllowRemote());
        group.setCheckRange(request.getCheckRange());
        group.setCheckLocation(request.getCheckLocation());
        group.setWifiSsid(request.getWifiSsid());
        group.setUpdateTime(LocalDateTime.now());

        attendanceGroupMapper.updateById(group);

        logger.info("更新考勤组成功: groupId={}", groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGroup(Long groupId, Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        attendanceGroupMapper.deleteById(groupId);

        // 同时删除成员关系
        attendanceGroupMemberMapper.delete(
                new LambdaQueryWrapper<ImAttendanceGroupMember>()
                        .eq(ImAttendanceGroupMember::getGroupId, groupId)
        );

        logger.info("删除考勤组成功: groupId={}", groupId);
    }

    @Override
    public ImAttendanceGroupVO getGroupDetail(Long groupId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        ImAttendanceGroupVO vo = new ImAttendanceGroupVO();
        BeanUtils.copyProperties(group, vo);

        // 获取负责人信息
        SysUser manager = userMapper.selectImUserById(group.getManagerId());
        if (manager != null) {
            vo.setManagerName(manager.getNickName());
        }

        // 解析工作日
        if (group.getWorkDays() != null) {
            List<Integer> workDays = Arrays.stream(group.getWorkDays().split(","))
                    .map(Integer::parseInt)
                    .collect(Collectors.toList());
            vo.setWorkDays(workDays);
        }

        // 统计成员数量
        Integer memberCount = attendanceGroupMapper.countMembers(groupId);
        vo.setMemberCount(memberCount != null ? memberCount : 0);

        return vo;
    }

    @Override
    public List<ImAttendanceGroupVO> getGroupList(Long userId) {
        List<ImAttendanceGroup> groups = attendanceGroupMapper.selectGroupsByUser(userId);
        if (groups.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量加载成员数量
        Map<Long, Integer> memberCountMap = new HashMap<>();
        for (ImAttendanceGroup group : groups) {
            Integer count = attendanceGroupMapper.countMembers(group.getId());
            memberCountMap.put(group.getId(), count != null ? count : 0);
        }

        return groups.stream().map(group -> {
            ImAttendanceGroupVO vo = new ImAttendanceGroupVO();
            BeanUtils.copyProperties(group, vo);

            if (group.getWorkDays() != null) {
                vo.setWorkDays(Arrays.stream(group.getWorkDays().split(","))
                        .map(Integer::parseInt)
                        .collect(Collectors.toList()));
            }

            vo.setMemberCount(memberCountMap.getOrDefault(group.getId(), 0));

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public ImAttendanceGroupVO getUserGroup(Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectByUserId(userId);
        if (group == null) {
            return null;
        }

        ImAttendanceGroupVO vo = new ImAttendanceGroupVO();
        BeanUtils.copyProperties(group, vo);

        if (group.getWorkDays() != null) {
            vo.setWorkDays(Arrays.stream(group.getWorkDays().split(","))
                    .map(Integer::parseInt)
                    .collect(Collectors.toList()));
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMembers(Long groupId, List<Long> memberIds, Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        List<ImAttendanceGroupMember> members = new ArrayList<>();
        for (Long memberId : memberIds) {
            // 检查是否已是成员
            ImAttendanceGroupMember existMember = attendanceGroupMemberMapper.selectByGroupAndUser(groupId, memberId);
            if (existMember != null && STATUS_ACTIVE.equals(existMember.getStatus())) {
                continue;
            }

            // 如果是重新加入，更新状态
            if (existMember != null) {
                existMember.setStatus(STATUS_ACTIVE);
                existMember.setLeaveTime(null);
                attendanceGroupMemberMapper.updateById(existMember);
                continue;
            }

            // 创建新成员
            ImAttendanceGroupMember member = new ImAttendanceGroupMember();
            member.setGroupId(groupId);
            member.setUserId(memberId);
            SysUser user = userMapper.selectImUserById(memberId);
            member.setUserName(user != null ? user.getNickName() : "");
            member.setRole(ROLE_MEMBER);
            member.setStatus(STATUS_ACTIVE);
            member.setJoinTime(LocalDateTime.now());
            member.setCreateTime(LocalDateTime.now());
            members.add(member);
        }

        if (!members.isEmpty()) {
            attendanceGroupMemberMapper.batchInsert(members);
        }

        logger.info("添加考勤组成员成功: groupId={}, count={}", groupId, members.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMembers(Long groupId, List<Long> memberIds, Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        attendanceGroupMemberMapper.batchUpdateStatus(groupId, memberIds, "LEFT");

        logger.info("移除考勤组成员成功: groupId={}, count={}", groupId, memberIds.size());
    }

    @Override
    public List<Long> getGroupMembers(Long groupId) {
        List<ImAttendanceGroupMember> members = attendanceGroupMemberMapper.selectByGroupId(groupId);
        return members.stream()
                .filter(m -> STATUS_ACTIVE.equals(m.getStatus()))
                .map(ImAttendanceGroupMember::getUserId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createShift(Long groupId, String shiftName, String workStartTime,
                           String workEndTime, Long userId) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        ImAttendanceShift shift = new ImAttendanceShift();
        shift.setGroupId(groupId);
        shift.setShiftName(shiftName);
        shift.setShiftType("NORMAL");
        shift.setWorkStartTime(workStartTime);
        shift.setWorkEndTime(workEndTime);
        shift.setCheckInBefore(ATTENDANCE_CHECK_IN_BEFORE_DEFAULT);
        shift.setCheckOutAfter(ATTENDANCE_CHECK_OUT_AFTER_DEFAULT);
        shift.setLateTolerance(0);
        shift.setEarlyTolerance(0);
        shift.setStatus(STATUS_ACTIVE);
        shift.setCreateTime(LocalDateTime.now());
        shift.setUpdateTime(LocalDateTime.now());

        attendanceShiftMapper.insert(shift);

        logger.info("创建班次成功: shiftId={}, shiftName={}", shift.getId(), shiftName);
        return shift.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteShift(Long shiftId, Long userId) {
        ImAttendanceShift shift = attendanceShiftMapper.selectById(shiftId);
        if (shift == null) {
            throw new BusinessException("班次不存在");
        }

        ImAttendanceGroup group = attendanceGroupMapper.selectById(shift.getGroupId());
        if (group == null || !group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此班次");
        }

        attendanceShiftMapper.deleteById(shiftId);

        logger.info("删除班次成功: shiftId={}", shiftId);
    }

    @Override
    public List<ImAttendanceShiftVO> getShiftList(Long groupId) {
        List<ImAttendanceShift> shifts = attendanceShiftMapper.selectByGroupId(groupId);

        return shifts.stream().map(shift -> {
            ImAttendanceShiftVO vo = new ImAttendanceShiftVO();
            BeanUtils.copyProperties(shift, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void schedule(Long groupId, Long userId, Long shiftId,
                        LocalDate startDate, LocalDate endDate, List<Integer> workDays) {
        ImAttendanceGroup group = attendanceGroupMapper.selectById(groupId);
        if (group == null) {
            throw new BusinessException("考勤组不存在");
        }

        if (!group.getManagerId().equals(userId)) {
            throw new BusinessException("无权限操作此考勤组");
        }

        ImAttendanceShift shift = attendanceShiftMapper.selectById(shiftId);
        if (shift == null) {
            throw new BusinessException("班次不存在");
        }

        // 获取考勤组成员
        List<Long> memberIds = getGroupMembers(groupId);

        // 批量创建排班记录
        List<ImAttendanceSchedule> schedules = new ArrayList<>();
        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            int dayOfWeek = currentDate.getDayOfWeek().getValue();
            if (workDays.contains(dayOfWeek)) {
                for (Long memberId : memberIds) {
                    ImAttendanceSchedule schedule = new ImAttendanceSchedule();
                    schedule.setGroupId(groupId);
                    schedule.setUserId(memberId);
                    schedule.setShiftId(shiftId);
                    schedule.setScheduleDate(currentDate);
                    schedule.setScheduleType("WORK");
                    schedule.setNeedCheckIn(true);
                    schedule.setCreateTime(LocalDateTime.now());
                    schedule.setUpdateTime(LocalDateTime.now());
                    schedules.add(schedule);
                }
            }
            currentDate = currentDate.plusDays(1);
        }

        if (!schedules.isEmpty()) {
            attendanceScheduleMapper.batchInsert(schedules);
        }

        logger.info("批量排班成功: groupId={}, count={}", groupId, schedules.size());
    }

    @Override
    public List<ImAttendanceShiftVO> getUserSchedule(Long userId, LocalDate startDate, LocalDate endDate) {
        List<ImAttendanceSchedule> schedules = attendanceScheduleMapper.selectUserSchedule(userId, startDate, endDate);
        if (schedules.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量加载班次信息
        List<Long> shiftIds = schedules.stream().map(ImAttendanceSchedule::getShiftId).distinct().collect(Collectors.toList());
        Map<Long, ImAttendanceShift> shiftMap = new HashMap<>();
        if (!shiftIds.isEmpty()) {
            List<ImAttendanceShift> shifts = attendanceShiftMapper.selectBatchIds(shiftIds);
            for (ImAttendanceShift shift : shifts) {
                shiftMap.put(shift.getId(), shift);
            }
        }

        return schedules.stream().map(schedule -> {
            ImAttendanceShift shift = shiftMap.get(schedule.getShiftId());
            if (shift != null) {
                ImAttendanceShiftVO vo = new ImAttendanceShiftVO();
                BeanUtils.copyProperties(shift, vo);
                return vo;
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }
}
