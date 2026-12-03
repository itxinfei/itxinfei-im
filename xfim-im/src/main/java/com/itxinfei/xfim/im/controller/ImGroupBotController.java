package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.domain.ImGroupBot;
import com.itxinfei.xfim.im.dto.groupbot.BotCreateRequest;
import com.itxinfei.xfim.im.dto.groupbot.BotRuleRequest;
import com.itxinfei.xfim.im.dto.groupbot.BotUpdateRequest;
import com.itxinfei.xfim.im.service.ImGroupBotService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 群机器人控制器
 *
 * 提供群机器人的创建、查询、更新、删除等功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/group/bot")
public class ImGroupBotController {

    private static final Logger log = LoggerFactory.getLogger(ImGroupBotController.class);

    private final ImGroupBotService groupBotService;

    public ImGroupBotController(ImGroupBotService groupBotService) {
        this.groupBotService = groupBotService;
    }

    /**
     * 创建群机器人
     *
     * @param request 创建请求
     * @return 机器人ID
     */
    
    @PostMapping("/create")
    public Result<Long> create(@Valid @RequestBody BotCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        log.info("创建群机器人: userId={}, groupId={}, botName={}",
                userId, request.getGroupId(), request.getBotName());
        Long botId = groupBotService.createBot(request, userId);
        return Result.success("机器人创建成功", botId);
    }

    /**
     * 更新群机器人
     *
     * @param request 更新请求
     * @return 操作结果
     */
    
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody BotUpdateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        groupBotService.updateBot(request, userId);
        return Result.success("机器人更新成功");
    }

    /**
     * 删除群机器人
     *
     * @param botId 机器人ID
     * @return 操作结果
     */
    
    @DeleteMapping("/{botId}")
    public Result<Void> delete(@PathVariable Long botId) {
        Long userId = SecurityUtils.getLoginUserId();
        groupBotService.deleteBot(botId, userId);
        return Result.success("机器人删除成功");
    }

    /**
     * 获取群组机器人列表
     *
     * @param groupId 群组ID
     * @return 机器人列表
     */
    
    @GetMapping("/list/{groupId}")
    public Result<List<ImGroupBot>> list(@PathVariable Long groupId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImGroupBot> bots = groupBotService.getGroupBots(groupId, userId);
        return Result.success(bots);
    }

    /**
     * 获取机器人详情
     *
     * @param botId 机器人ID
     * @return 机器人详情
     */
    
    @GetMapping("/{botId}")
    public Result<ImGroupBot> getDetail(@PathVariable Long botId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImGroupBot bot = groupBotService.getBotDetail(botId, userId);
        return Result.success(bot);
    }

    /**
     * 添加机器人规则
     *
     * @param botId   机器人ID
     * @param request 规则请求
     * @return 规则ID
     */
    
    @PostMapping("/{botId}/rule")
    public Result<Long> addRule(@PathVariable Long botId, @Valid @RequestBody BotRuleRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long ruleId = groupBotService.addRule(botId, request, userId);
        return Result.success("规则添加成功", ruleId);
    }

    /**
     * 更新机器人规则
     *
     * @param ruleId  规则ID
     * @param request 规则请求
     * @return 操作结果
     */
    
    @PutMapping("/rule/{ruleId}")
    public Result<Void> updateRule(@PathVariable Long ruleId, @Valid @RequestBody BotRuleRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        groupBotService.updateRule(ruleId, request, userId);
        return Result.success("规则更新成功");
    }

    /**
     * 删除机器人规则
     *
     * @param ruleId 规则ID
     * @return 操作结果
     */
    
    @DeleteMapping("/rule/{ruleId}")
    public Result<Void> deleteRule(@PathVariable Long ruleId) {
        Long userId = SecurityUtils.getLoginUserId();
        groupBotService.deleteRule(ruleId, userId);
        return Result.success("规则删除成功");
    }

    /**
     * 启用/禁用机器人
     *
     * @param botId   机器人ID
     * @param enabled 是否启用
     * @return 操作结果
     */
    
    @PutMapping("/{botId}/enabled")
    public Result<Void> setEnabled(@PathVariable Long botId, @RequestParam Boolean enabled) {
        Long userId = SecurityUtils.getLoginUserId();
        groupBotService.setBotEnabled(botId, enabled, userId);
        return Result.success("机器人状态已更新");
    }
}

