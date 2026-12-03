package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.service.ImGroupMuteService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 群组禁言控制器
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/group/mute")
public class ImGroupMuteController {

    private final ImGroupMuteService groupMuteService;

    public ImGroupMuteController(ImGroupMuteService groupMuteService) {
        this.groupMuteService = groupMuteService;
    }

    /**
     * 设置全员禁言
     *
     * @param groupId 群组ID
     * @param allMuted 是否全员禁言
     * @return 操作结果
     */
    
    @PutMapping("/all/{groupId}")
    public Result<Void> setAllMuted(
            @PathVariable Long groupId,
            @RequestParam Boolean allMuted) {
        Long userId = SecurityUtils.getLoginUserId();
        groupMuteService.setAllMuted(groupId, allMuted, userId);
        return Result.success(allMuted ? "已开启全员禁言" : "已关闭全员禁言");
    }

    /**
     * 禁言单个成员
     *
     * @param groupId 群组ID
     * @param targetUserId 被禁言成员ID
     * @param muteDuration 禁言时长（分钟）
     * @return 操作结果
     */
    
    @PostMapping("/member/{groupId}/{targetUserId}")
    public Result<Void> muteMember(
            @PathVariable Long groupId,
            @PathVariable Long targetUserId,
            @RequestParam Integer muteDuration) {
        Long userId = SecurityUtils.getLoginUserId();
        groupMuteService.muteMember(groupId, targetUserId, muteDuration, userId);
        return Result.success("成员已禁言");
    }

    /**
     * 解除成员禁言
     *
     * @param groupId 群组ID
     * @param targetUserId 被解除禁言成员ID
     * @return 操作结果
     */
    
    @DeleteMapping("/member/{groupId}/{targetUserId}")
    public Result<Void> unmuteMember(
            @PathVariable Long groupId,
            @PathVariable Long targetUserId) {
        Long userId = SecurityUtils.getLoginUserId();
        groupMuteService.unmuteMember(groupId, targetUserId, userId);
        return Result.success("已解除禁言");
    }

    /**
     * 批量禁言成员
     *
     * @param groupId 群组ID
     * @param userIds 被禁言成员ID列表
     * @param muteDuration 禁言时长（分钟）
     * @return 操作结果
     */
    
    @PostMapping("/batch/{groupId}")
    public Result<Void> batchMuteMembers(
            @PathVariable Long groupId,
            @RequestBody List<Long> userIds,
            @RequestParam Integer muteDuration) {
        Long userId = SecurityUtils.getLoginUserId();
        groupMuteService.batchMuteMembers(groupId, userIds, muteDuration, userId);
        return Result.success("批量禁言成功");
    }

    /**
     * 检查用户是否被禁言
     *
     * @param groupId 群组ID
     * @param checkUserId 要检查的用户ID
     * @return 是否被禁言
     */
    
    @GetMapping("/check/{groupId}/{checkUserId}")
    public Result<Boolean> isUserMuted(
            @PathVariable Long groupId,
            @PathVariable Long checkUserId) {
        boolean isMuted = groupMuteService.isUserMuted(groupId, checkUserId);
        return Result.success(isMuted);
    }

    /**
     * 获取用户禁言到期时间
     *
     * @param groupId 群组ID
     * @param checkUserId 要检查的用户ID
     * @return 禁言到期时间
     */
    
    @GetMapping("/endTime/{groupId}/{checkUserId}")
    public Result<LocalDateTime> getMuteEndTime(
            @PathVariable Long groupId,
            @PathVariable Long checkUserId) {
        LocalDateTime endTime = groupMuteService.getMuteEndTime(groupId, checkUserId);
        return Result.success(endTime);
    }

    /**
     * 检查群组是否全员禁言
     *
     * @param groupId 群组ID
     * @return 是否全员禁言
     */
    
    @GetMapping("/all/{groupId}")
    public Result<Boolean> isAllMuted(
            @PathVariable Long groupId) {
        boolean allMuted = groupMuteService.isAllMuted(groupId);
        return Result.success(allMuted);
    }
}

