package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.service.ImMessageEditHistoryService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.message.MessageEditHistoryVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息编辑历史控制器
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/message/edit-history")
public class ImMessageEditHistoryController {

    private static final Logger log = LoggerFactory.getLogger(ImMessageEditHistoryController.class);

    private final ImMessageEditHistoryService editHistoryService;

    public ImMessageEditHistoryController(ImMessageEditHistoryService editHistoryService) {
        this.editHistoryService = editHistoryService;
    }

    /**
     * 获取消息编辑历史列表
     *
     * @param messageId 消息 ID
     * @return 编辑历史列表
     */
    
    @GetMapping("/{messageId}")
    public Result<List<MessageEditHistoryVO>> getEditHistory(@PathVariable Long messageId) {
        Long userId = SecurityUtils.getLoginUserId();
        log.info("查询消息编辑历史：messageId={}, userId={}", messageId, userId);
        return Result.success(editHistoryService.getEditHistory(messageId, userId));
    }

    /**
     * 获取消息编辑统计
     *
     * @param messageId 消息 ID
     * @return 编辑统计信息
     */
    
    @GetMapping("/stats/{messageId}")
    public Result<Map<String, Object>> getEditStats(@PathVariable Long messageId) {
        Long userId = SecurityUtils.getLoginUserId();
        Integer editTimes = editHistoryService.countEditTimes(messageId, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("messageId", messageId);
        result.put("editTimes", editTimes != null ? editTimes : 0);
        return Result.success(result);
    }
}

