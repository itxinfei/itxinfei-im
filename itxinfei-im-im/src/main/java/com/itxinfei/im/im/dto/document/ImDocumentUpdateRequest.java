package com.itxinfei.im.im.dto.document;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 更新文档请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImDocumentUpdateRequest {

    /**
     * 文档ID
     */
    @NotNull(message = "文档ID不能为空")
    private Long id;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文档内容
     */
    private String content;

    /**
     * 是否自动保存（不创建新版本）
     */
    private Boolean autoSave;

    /**
     * 修改说明
     */
    private String changeDescription;
}
