package com.itxinfei.xfim.im.dto.conversation;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;
import jakarta.validation.constraints.Size;
import java.io.Serializable;

/**
 * 会话草稿更新请求
 *
 * @author itxinfei
 */
@Data
public class ImConversationDraftRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 草稿内容
     * 为空表示清除草稿
     */
    @Size(max = 1000, message = "草稿内容不能超过1000个字符")
    private String draft;
}
