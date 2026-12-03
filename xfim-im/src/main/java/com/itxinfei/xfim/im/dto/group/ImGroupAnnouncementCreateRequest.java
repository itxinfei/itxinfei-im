package com.itxinfei.xfim.im.dto.group;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 群组公告创建请求DTO
 *
 * @author itxinfei
 */
@Data

public class ImGroupAnnouncementCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotNull(message = "群组ID不能为空")
    private Long groupId;

    
    @NotBlank(message = "公告内容不能为空")
    private String content;

    
    private Integer type = 1;

    
    private Integer isPinned = 0;

    
    private String attachmentUrl;

    
    private Integer expireMinutes = 0;
}

