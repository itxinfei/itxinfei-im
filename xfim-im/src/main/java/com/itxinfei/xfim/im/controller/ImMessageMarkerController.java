package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.service.ImMessageMarkerService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.marker.ImMessageMarkerVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息标记控制器
 * 提供消息标记、待办提醒等功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/message/marker")
public class ImMessageMarkerController {

    private static final Logger log = LoggerFactory.getLogger(ImMessageMarkerController.class);

    private final ImMessageMarkerService messageMarkerService;

    /**
     * 构造器注入依赖
     *
     * @param messageMarkerService 消息标记服务
     */
    public ImMessageMarkerController(ImMessageMarkerService messageMarkerService) {
        this.messageMarkerService = messageMarkerService;
    }

    /**
     * 标记消息
     */
    
    @PostMapping("/mark")
    public Result<Long> markMessage(
             @RequestParam Long messageId,
             @RequestParam(defaultValue = "FLAG") String markerType,
             @RequestParam(required = false) String color) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            Long markerId = messageMarkerService.markMessage(messageId, markerType, color, userId);
            return Result.success("标记成功", markerId);
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("标记消息失败: messageId={}, userId={}", messageId, userId, e);
            return Result.fail("标记失败");
        }
    }

    /**
     * 取消标记
     */
    
    @DeleteMapping("/unmark")
    public Result<Void> unmarkMessage(
             @RequestParam Long messageId,
             @RequestParam(required = false) String markerType) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            messageMarkerService.unmarkMessage(messageId, markerType, userId);
            return Result.success("取消成功");
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("取消标记失败: messageId={}, userId={}", messageId, userId, e);
            return Result.fail("取消失败");
        }
    }

    /**
     * 设置待办提醒
     */
    
    @PostMapping("/todo")
    public Result<Long> setTodoReminder(
             @RequestParam Long messageId,
             @RequestParam LocalDateTime remindTime,
             @RequestParam(required = false) String remark) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            Long markerId = messageMarkerService.setTodoReminder(messageId, remindTime, remark, userId);
            return Result.success("设置成功", markerId);
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("设置待办失败: messageId={}, userId={}", messageId, userId, e);
            return Result.fail("设置失败");
        }
    }

    /**
     * 完成待办
     */
    
    @PostMapping("/todo/{markerId}/complete")
    public Result<Void> completeTodo(
             @PathVariable Long markerId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            messageMarkerService.completeTodo(markerId, userId);
            return Result.success("已完成");
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("完成待办失败: markerId={}, userId={}", markerId, userId, e);
            return Result.fail("操作失败");
        }
    }

    /**
     * 重启待办
     */
    
    @PostMapping("/todo/{markerId}/reopen")
    public Result<Void> reopenTodo(
             @PathVariable Long markerId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            messageMarkerService.reopenTodo(markerId, userId);
            return Result.success("已重启");
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("重启待办失败: markerId={}, userId={}", markerId, userId, e);
            return Result.fail("操作失败");
        }
    }

    /**
     * 获取用户的标记列表
     */
    
    @GetMapping("/list")
    public Result<List<ImMessageMarkerVO>> getUserMarkers(
             @RequestParam(required = false) String markerType) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImMessageMarkerVO> markers = messageMarkerService.getUserMarkers(userId, markerType);
            return Result.success(markers);
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("获取标记列表失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 获取消息的标记列表
     */
    
    @GetMapping("/message/{messageId}")
    public Result<List<ImMessageMarkerVO>> getMessageMarkers(
             @PathVariable Long messageId) {
        Long userId = SecurityUtils.getLoginUserId();
        try {
            List<ImMessageMarkerVO> markers = messageMarkerService.getMessageMarkers(messageId, userId);
            return Result.success(markers);
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("获取消息标记失败: messageId={}", messageId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 获取待办数量
     */
    
    @GetMapping("/todo/count")
    public Result<Integer> getUserTodoCount() {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            Integer count = messageMarkerService.getUserTodoCount(userId);
            return Result.success(count);
        } catch (BusinessException e) {
            // 越权/不存在等业务异常交给全局处理器，返回明确原因而不是笼统的"操作失败"
            throw e;
        } catch (Exception e) {
            log.error("获取待办数量失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }
}

