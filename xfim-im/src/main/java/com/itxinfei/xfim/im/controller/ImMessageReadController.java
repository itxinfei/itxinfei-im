package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.service.ImMessageReadService;
import com.itxinfei.xfim.im.vo.message.ImMessageReadDetailVO;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.web.bind.annotation.*;

/**
 * 消息读取状态控制器
 */
@RestController
@RequestMapping("/api/im/message/read")
public class ImMessageReadController {

    private final ImMessageReadService messageReadService;

    public ImMessageReadController(ImMessageReadService messageReadService) {
        this.messageReadService = messageReadService;
    }

    /**
     * 获取指定消息的已读详情
     */
    @GetMapping("/detail/{messageId}")
    public Result<ImMessageReadDetailVO> getReadDetail(@PathVariable Long messageId) {
        Long currentUserId = SecurityUtils.getLoginUserId();
        ImMessageReadDetailVO detail = messageReadService.getMessageReadDetail(messageId, currentUserId);
        return Result.success(detail);
    }

    /**
     * 获取消息已读状态（已读人数和百分比）
     * @param messageId 消息ID
     */
    @GetMapping("/status/{messageId}")
    public Result<ImMessageReadDetailVO> getMessageReadStatus(@PathVariable Long messageId) {
        Long currentUserId = SecurityUtils.getLoginUserId();
        ImMessageReadDetailVO detail = messageReadService.getMessageReadDetail(messageId, currentUserId);
        return Result.success(detail);
    }
}
