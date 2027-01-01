package com.itxinfei.im.im.controller;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.common.Result;
import com.itxinfei.im.im.dto.translation.LanguageInfo;
import com.itxinfei.im.im.dto.translation.TranslationRequest;
import com.itxinfei.im.im.dto.translation.TranslationResponse;
import com.itxinfei.im.im.service.ImTranslationService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 翻译控制器
 *
 * @author itxinfei（心飞为你飞）
 */

@RestController
@RequestMapping("/api/im/translation")
public class ImTranslationController {

    @Resource
    private ImTranslationService translationService;

    /**
     * 翻译文本
     */
    
    @PostMapping("/translate")
    public Result<TranslationResponse> translate(@Validated @RequestBody TranslationRequest request) {
        TranslationResponse response = translationService.translate(request);
        return Result.success(response);
    }

    /**
     * 获取支持的语言列表
     */
    
    @GetMapping("/languages")
    public Result<List<LanguageInfo>> getSupportedLanguages() {
        List<LanguageInfo> languages = translationService.getSupportedLanguages();
        return Result.success(languages);
    }

    /**
     * 检测文本语言
     */
    
    @GetMapping("/detect")
    public Result<String> detectLanguage(@RequestParam("text") String text) {
        String language = translationService.detectLanguage(text);
        return Result.success(language);
    }
}

