package com.itxinfei.xfim.im.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.domain.ImScheduleEvent;
import com.itxinfei.xfim.im.domain.ImScheduleParticipant;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.schedule.ScheduleEventCreateRequest;
import com.itxinfei.xfim.im.dto.schedule.ScheduleEventQueryRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImScheduleEventMapper;
import com.itxinfei.xfim.im.mapper.ImScheduleParticipantMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImScheduleEventService;

import java.util.Set;
import java.util.stream.Collectors;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.schedule.ScheduleEventDetailVO;
import com.itxinfei.xfim.im.vo.schedule.ScheduleParticipantVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 日程事件服务实现
 */
@Service
public class ImScheduleEventServiceImpl implements ImScheduleEventService {

    private static final String EVENT_STATUS_SCHEDULED = "SCHEDULED";
    private static final String EVENT_STATUS_CANCELLED = "CANCELLED";
    private static final String EVENT_STATUS_COMPLETED = "COMPLETED";
    private static final String PARTICIPANT_STATUS_PENDING = "PENDING";
    private static final String PARTICIPANT_STATUS_ACCEPTED = "ACCEPTED";
    private static final String PARTICIPANT_STATUS_DECLINED = "DECLINED";
    private static final String RECURRENCE_TYPE_NONE = "NONE";
    private static final String RECURRENCE_TYPE_DAILY = "DAILY";
    private static final String RECURRENCE_TYPE_WEEKLY = "WEEKLY";
    private static final String RECURRENCE_TYPE_MONTHLY = "MONTHLY";
    private static final String RECURRENCE_TYPE_CUSTOM = "CUSTOM";
    private static final String VISIBILITY_PRIVATE = "PRIVATE";
    private static final String VISIBILITY_DEPARTMENT = "DEPARTMENT";
    private static final String VISIBILITY_PUBLIC = "PUBLIC";

    @Autowired
    private ImScheduleEventMapper eventMapper;

    @Autowired
    private ImScheduleParticipantMapper participantMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createEvent(ScheduleEventCreateRequest request, Long userId) {
        ImScheduleEvent event = new ImScheduleEvent();
        BeanUtils.copyProperties(request, event);
        event.setUserId(userId);
        event.setIsAllDay(Boolean.TRUE.equals(request.getIsAllDay()) ? 1 : 0);
        event.setStatus(EVENT_STATUS_SCHEDULED);
        eventMapper.insert(event);

        // 批量添加参与人
        if (CollUtil.isNotEmpty(request.getParticipantIds())) {
            // 批量验证用户存在性
            List<Long> validUserIds = request.getParticipantIds().stream()
                    .filter(id -> !id.equals(userId))
                    .collect(Collectors.toList());
            if (!validUserIds.isEmpty()) {
                List<SysUser> users = userMapper.selectImUserListByIds(validUserIds);
                Set<Long> existingIds = users.stream().map(SysUser::getUserId).collect(Collectors.toSet());
                validUserIds = validUserIds.stream().filter(existingIds::contains).collect(Collectors.toList());
            }

            for (Long participantId : validUserIds) {
                ImScheduleParticipant participant = new ImScheduleParticipant();
                participant.setEventId(event.getId());
                participant.setUserId(participantId);
                participant.setStatus(PARTICIPANT_STATUS_PENDING);
                participant.setCreateTime(LocalDateTime.now());
                participantMapper.insert(participant);
            }
        }

        return event.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEvent(Long eventId, ScheduleEventCreateRequest request, Long userId) {
        ImScheduleEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            BusinessExceptionHelper.throwScheduleEventNotFound();
        }
        if (!event.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }

        BeanUtils.copyProperties(request, event);
        event.setIsAllDay(Boolean.TRUE.equals(request.getIsAllDay()) ? 1 : 0);
        eventMapper.updateById(event);

        // 更新参与人
        participantMapper.deleteByEventId(eventId);

        if (CollUtil.isNotEmpty(request.getParticipantIds())) {
            // 批量验证用户
            List<Long> validUserIds = request.getParticipantIds().stream()
                    .filter(id -> !id.equals(userId))
                    .collect(Collectors.toList());
            if (!validUserIds.isEmpty()) {
                List<SysUser> users = userMapper.selectImUserListByIds(validUserIds);
                Set<Long> existingIds = users.stream().map(SysUser::getUserId).collect(Collectors.toSet());
                validUserIds = validUserIds.stream().filter(existingIds::contains).collect(Collectors.toList());
            }

            for (Long participantId : validUserIds) {
                ImScheduleParticipant participant = new ImScheduleParticipant();
                participant.setEventId(eventId);
                participant.setUserId(participantId);
                participant.setStatus(PARTICIPANT_STATUS_PENDING);
                participant.setCreateTime(LocalDateTime.now());
                participantMapper.insert(participant);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEvent(Long eventId, Long userId) {
        ImScheduleEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            BusinessExceptionHelper.throwScheduleEventNotFound();
        }
        if (!event.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }
        eventMapper.deleteById(eventId);
    }

    @Override
    public ScheduleEventDetailVO getEventDetail(Long eventId, Long userId) {
        ImScheduleEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            BusinessExceptionHelper.throwScheduleEventNotFound();
        }

        ScheduleEventDetailVO vo = new ScheduleEventDetailVO();
        BeanUtils.copyProperties(event, vo);
        vo.setIsAllDay(event.getIsAllDay() == 1);

        // 获取创建人信息
        SysUser user = userMapper.selectImUserById(event.getUserId());
        if (user != null) {
            vo.setUserName(user.getNickName());
            vo.setUserAvatar(user.getAvatar());
        }

        // 获取参与人列表
        List<ImScheduleParticipant> participants = participantMapper.selectByEventId(eventId);
        vo.setParticipants(convertToParticipantVOList(participants));
        vo.setParticipantCount(participants.size());

        // 检查当前用户的参与状态
        if (!event.getUserId().equals(userId)) {
            ImScheduleParticipant myParticipation = participantMapper.selectByEventAndUser(eventId, userId);
            if (myParticipation != null) {
                vo.setParticipantStatus(myParticipation.getStatus());
                vo.setIsAccepted(PARTICIPANT_STATUS_ACCEPTED.equals(myParticipation.getStatus()));
            }
        }

        // 设置类型名称
        vo.setRecurrenceTypeName(getRecurrenceTypeName(event.getRecurrenceType()));
        vo.setVisibilityName(getVisibilityName(event.getVisibility()));
        vo.setStatusName(getStatusName(event.getStatus()));

        return vo;
    }

    @Override
    public IPage<ScheduleEventDetailVO> getEventPage(ScheduleEventQueryRequest request, Long userId) {
        Page<ImScheduleEvent> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<ImScheduleEvent> eventPage = eventMapper.selectEventPage(page, request, userId);

        Page<ScheduleEventDetailVO> resultPage = new Page<>(eventPage.getCurrent(), eventPage.getSize(), eventPage.getTotal());
        List<ScheduleEventDetailVO> voList = eventPage.getRecords().stream()
                .map(this::convertToDetailVO)
                .collect(Collectors.toList());
        resultPage.setRecords(voList);

        return resultPage;
    }

    @Override
    public List<ScheduleEventDetailVO> getEventsByTimeRange(LocalDateTime startTime, LocalDateTime endTime, Long userId) {
        List<ImScheduleEvent> events = eventMapper.selectByTimeRange(userId, startTime, endTime);
        return events.stream()
                .map(this::convertToDetailVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void respondToInvite(Long eventId, Long userId, Boolean accepted) {
        ImScheduleEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            BusinessExceptionHelper.throwScheduleEventNotFound();
        }

        ImScheduleParticipant participant = participantMapper.selectByEventAndUser(eventId, userId);
        if (participant == null) {
            BusinessExceptionHelper.throwNoPermission();
        }

        participant.setStatus(accepted ? PARTICIPANT_STATUS_ACCEPTED : PARTICIPANT_STATUS_DECLINED);
        participant.setResponseTime(LocalDateTime.now());
        participantMapper.updateById(participant);
    }

    @Override
    public List<ScheduleParticipantVO> getParticipants(Long eventId) {
        List<ImScheduleParticipant> participants = participantMapper.selectByEventId(eventId);
        return convertToParticipantVOList(participants);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelEvent(Long eventId, Long userId) {
        ImScheduleEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            BusinessExceptionHelper.throwScheduleEventNotFound();
        }
        if (!event.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }

        event.setStatus(EVENT_STATUS_CANCELLED);
        eventMapper.updateById(event);
    }

    /**
     * 转换为详情VO
     */
    private ScheduleEventDetailVO convertToDetailVO(ImScheduleEvent event) {
        ScheduleEventDetailVO vo = new ScheduleEventDetailVO();
        BeanUtils.copyProperties(event, vo);
        vo.setIsAllDay(event.getIsAllDay() == 1);

        SysUser user = userMapper.selectImUserById(event.getUserId());
        if (user != null) {
            vo.setUserName(user.getNickName());
            vo.setUserAvatar(user.getAvatar());
        }

        vo.setParticipantCount(participantMapper.countByEventId(event.getId()));

        vo.setRecurrenceTypeName(getRecurrenceTypeName(event.getRecurrenceType()));
        vo.setVisibilityName(getVisibilityName(event.getVisibility()));
        vo.setStatusName(getStatusName(event.getStatus()));

        return vo;
    }

    /**
     * 转换参与人列表
     */
    private List<ScheduleParticipantVO> convertToParticipantVOList(List<ImScheduleParticipant> participants) {
        if (CollUtil.isEmpty(participants)) {
            return new ArrayList<>();
        }

        return participants.stream()
                .map(p -> {
                    ScheduleParticipantVO vo = new ScheduleParticipantVO();
                    vo.setId(p.getId());
                    vo.setUserId(p.getUserId());
                    vo.setUserName(p.getUserName());
                    vo.setUserAvatar(p.getUserAvatar());
                    vo.setStatus(p.getStatus());
                    vo.setStatusName(getParticipantStatusName(p.getStatus()));
                    vo.setResponseTime(p.getResponseTime());
                    return vo;
                })
                .collect(Collectors.toList());
    }

    private String getRecurrenceTypeName(String type) {
        if (type == null) {
            return "不重复";
        } else if (RECURRENCE_TYPE_NONE.equals(type)) {
            return "不重复";
        } else if (RECURRENCE_TYPE_DAILY.equals(type)) {
            return "每天";
        } else if (RECURRENCE_TYPE_WEEKLY.equals(type)) {
            return "每周";
        } else if (RECURRENCE_TYPE_MONTHLY.equals(type)) {
            return "每月";
        } else if (RECURRENCE_TYPE_CUSTOM.equals(type)) {
            return "自定义";
        }
        return type;
    }

    private String getVisibilityName(String visibility) {
        if (VISIBILITY_PRIVATE.equals(visibility)) {
            return "私有";
        } else if (VISIBILITY_DEPARTMENT.equals(visibility)) {
            return "部门";
        } else if (VISIBILITY_PUBLIC.equals(visibility)) {
            return "公开";
        }
        return visibility;
    }

    private String getStatusName(String status) {
        if (EVENT_STATUS_SCHEDULED.equals(status)) {
            return "已安排";
        } else if (EVENT_STATUS_CANCELLED.equals(status)) {
            return "已取消";
        } else if (EVENT_STATUS_COMPLETED.equals(status)) {
            return "已完成";
        }
        return status;
    }

    private String getParticipantStatusName(String status) {
        if (PARTICIPANT_STATUS_PENDING.equals(status)) {
            return "待确认";
        } else if (PARTICIPANT_STATUS_ACCEPTED.equals(status)) {
            return "已接受";
        } else if (PARTICIPANT_STATUS_DECLINED.equals(status)) {
            return "已拒绝";
        }
        return status;
    }
}
