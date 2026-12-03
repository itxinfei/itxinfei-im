package com.itxinfei.xfim.im.dto.translation;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 翻译响应VO
 *
 * @author itxinfei
 */
@Data

public class TranslationResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 原文
     */
    
    private String originalText;

    /**
     * 译文
     */
    
    private String translatedText;

    /**
     * 源语言
     */
    
    private String fromLanguage;

    /**
     * 目标语言
     */
    
    private String toLanguage;

    /**
     * 翻译服务提供商
     */
    
    private String provider;

    /**
     * 是否检测到的源语言
     */
    
    private Boolean languageDetected;
}

