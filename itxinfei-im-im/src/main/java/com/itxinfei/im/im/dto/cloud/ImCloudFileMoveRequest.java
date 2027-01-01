package com.itxinfei.im.im.dto.cloud;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 文件移动请求DTO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data

public class ImCloudFileMoveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 要移动的文件ID列表
     */
    
    @NotEmpty(message = "文件ID列表不能为空")
    private List<Long> fileIds;

    /**
     * 目标文件夹ID
     */
    
    @NotNull(message = "目标文件夹ID不能为空")
    private Long targetFolderId;
}

