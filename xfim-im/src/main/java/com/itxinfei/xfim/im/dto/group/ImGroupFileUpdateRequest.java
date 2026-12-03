package com.itxinfei.xfim.im.dto.group;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 群组文件更新请求DTO
 *
 * @author itxinfei
 */
@Data

public class ImGroupFileUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    
    @NotBlank(message = "文件名称不能为空")
    private String fileName;

    
    private String category;

    
    private String permission;
}

