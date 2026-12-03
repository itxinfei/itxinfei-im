package com.itxinfei.xfim.im.dto.ai;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文档摘要响应VO
 *
 * @author itxinfei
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

