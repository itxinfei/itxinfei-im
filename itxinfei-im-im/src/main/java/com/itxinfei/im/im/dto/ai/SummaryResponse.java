package com.itxinfei.im.im.dto.ai;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文档摘要响应VO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class SummaryResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 摘要内容
     */
    
    private String summary;

    /**
     * 关键点列表
     */
    
    private List<String> keyPoints;

    /**
     * 原文长度
     */
    
    private Integer originalLength;

    /**
     * 摘要长度
     */
    
    private Integer summaryLength;
}

