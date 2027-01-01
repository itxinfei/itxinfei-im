package com.itxinfei.im.im.dto.translation;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 翻译请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class TranslationRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 待翻译的文本内容
     */
    
    @NotBlank(message = "翻译内容不能为空")
    private String text;

    /**
     * 源语言（可选，系统可自动检测）
     * 支持：auto(自动检测)、zh(中文)、en(英文)、ja(日文)、ko(韩文)等
     */
    
    private String from = "auto";

    /**
     * 目标语言
     * 支持：zh(中文)、en(英文)、ja(日文)、ko(韩文)等
     */
    
    @NotBlank(message = "目标语言不能为空")
    private String to;

    /**
     * 翻译服务提供商（可选，默认使用系统配置）
     * 支持：baidu(百度翻译)、tencent(腾讯翻译)
     */
    
    private String provider;
}

