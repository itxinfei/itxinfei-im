package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.ai.ChatRequest;
import com.itxinfei.xfim.im.dto.ai.ChatResponse;
import com.itxinfei.xfim.im.dto.ai.SummaryRequest;
import com.itxinfei.xfim.im.dto.ai.SummaryResponse;
import com.itxinfei.xfim.im.service.ImAIService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * AI助手控制器
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/ai")
public class ImAIController {

    private final ImAIService aiService;

    /**
     * 构造器注入依赖
     *
     * @param aiService AI服务
     */
    public ImAIController(ImAIService aiService) {
        this.aiService = aiService;
    }

    /**
     * AI聊天对话
     */
    
    @PostMapping("/chat")
    public Result<ChatResponse> chat(@Validated @RequestBody ChatRequest request) {
        ChatResponse response = aiService.chat(request);
        return Result.success(response);
    }

    /**
     * 生成文档摘要
     */
    
    @PostMapping("/summarize")
    public Result<SummaryResponse> summarize(@Validated @RequestBody SummaryRequest request) {
        SummaryResponse response = aiService.summarize(request);
        return Result.success(response);
    }

    /**
     * 清除对话上下文
     */
    
    @DeleteMapping("/conversation/{conversationId}")
    public Result<Void> clearConversation(
            @PathVariable("conversationId") String conversationId) {
        Long userId = SecurityUtils.getLoginUserId();
        aiService.clearConversation(conversationId, userId);
        return Result.success();
    }

    /**
     * 获取支持的AI模型
     */
    
    @GetMapping("/models")
    public Result<String[]> getSupportedModels() {
        String[] models = aiService.getSupportedModels();
        return Result.success(models);
    }
}

