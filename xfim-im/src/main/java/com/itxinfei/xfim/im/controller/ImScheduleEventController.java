package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.schedule.ScheduleEventCreateRequest;
import com.itxinfei.xfim.im.dto.schedule.ScheduleEventQueryRequest;
import com.itxinfei.xfim.im.service.ImScheduleEventService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.schedule.ScheduleEventDetailVO;
import com.itxinfei.xfim.im.vo.schedule.ScheduleParticipantVO;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 日程管理控制器
 */

@RestController
@RequestMapping("/api/im/schedule")
public class ImScheduleEventController {

    private final ImScheduleEventService scheduleEventService;

    /**
     * 构造器注入依赖
     *
     * @param scheduleEventService 日程服务
     */
    public ImScheduleEventController(ImScheduleEventService scheduleEventService) {
        this.scheduleEventService = scheduleEventService;
    }

    /**
     * 创建日程
     */
    
    @PostMapping
    public Result<Long> createEvent(
            @Valid @RequestBody ScheduleEventCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long eventId = scheduleEventService.createEvent(request, userId);
        return Result.success("创建成功", eventId);
    }

    /**
     * 更新日程
     */
    
    @PutMapping("/{eventId}")
    public Result<Void> updateEvent(
            @PathVariable Long eventId,
            @Valid @RequestBody ScheduleEventCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        scheduleEventService.updateEvent(eventId, request, userId);
        return Result.success("更新成功");
    }

    /**
     * 删除日程
     */
    
    @DeleteMapping("/{eventId}")
    public Result<Void> deleteEvent(
            @PathVariable Long eventId) {
        Long userId = SecurityUtils.getLoginUserId();
        scheduleEventService.deleteEvent(eventId, userId);
        return Result.success("删除成功");
    }

    /**
     * 获取日程详情
     */
    
    @GetMapping("/{eventId}")
    public Result<ScheduleEventDetailVO> getEventDetail(
            @PathVariable Long eventId) {
        Long userId = SecurityUtils.getLoginUserId();
        ScheduleEventDetailVO detail = scheduleEventService.getEventDetail(eventId, userId);
        return Result.success(detail);
    }

    /**
     * 分页查询日程列表
     */
    
    @PostMapping("/page")
    public Result<IPage<ScheduleEventDetailVO>> getEventPage(
            @RequestBody ScheduleEventQueryRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        IPage<ScheduleEventDetailVO> page = scheduleEventService.getEventPage(request, userId);
        return Result.success(page);
    }

    /**
     * 获取指定时间范围内的日程
     */
    
    @GetMapping("/range")
    public Result<List<ScheduleEventDetailVO>> getEventsByTimeRange(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ScheduleEventDetailVO> events = scheduleEventService.getEventsByTimeRange(startTime, endTime, userId);
        return Result.success(events);
    }

    /**
     * 回复参与邀请
     */
    
    @PutMapping("/{eventId}/respond")
    public Result<Void> respondToInvite(
            @PathVariable Long eventId,
            @RequestParam Boolean accepted) {
        Long userId = SecurityUtils.getLoginUserId();
        scheduleEventService.respondToInvite(eventId, userId, accepted);
        return Result.success(accepted ? "已接受" : "已拒绝");
    }

    /**
     * 获取参与人列表
     */
    
    @GetMapping("/{eventId}/participants")
    public Result<List<ScheduleParticipantVO>> getParticipants(@PathVariable Long eventId) {
        List<ScheduleParticipantVO> participants = scheduleEventService.getParticipants(eventId);
        return Result.success(participants);
    }

    /**
     * 取消日程
     */
    
    @PutMapping("/{eventId}/cancel")
    public Result<Void> cancelEvent(
            @PathVariable Long eventId) {
        Long userId = SecurityUtils.getLoginUserId();
        scheduleEventService.cancelEvent(eventId, userId);
        return Result.success("已取消");
    }
}

