package com.itxinfei.im.im.vo.transcript;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import lombok.Data;

import java.io.Serializable;

/**
 * 语音转文字统计结果VO
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class VoiceTranscriptStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 总转写次数
     */
    private Integer totalCount;

    /**
     * 成功次数
     */
    private Integer successCount;

    /**
     * 失败次数
     */
    private Integer failedCount;

    /**
     * 待处理次数
     */
    private Integer pendingCount;
}
