package com.itxinfei.im.im.vo.file;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 分片直传初始化响应VO
 *
 * <p>客户端对返回的每片 uploadUrl 直接 PUT 分片字节，全部完成后调用 complete 合并。
 * 上传中断后再次 init（带上 resumeUploadId）只返回缺失分片的地址，实现断点续传。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImFileChunkDirectInitVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 上传任务ID（续传时回传） */
    private String uploadId;

    /** 最终对象键（合并后文件的存储路径） */
    private String objectKey;

    /** 分片大小（字节） */
    private Integer chunkSize;

    /** 总分片数 */
    private Integer totalChunks;

    /** 已传完的分片序号（从1开始） */
    private List<Integer> uploadedChunks;

    /** 待上传分片与各自的预签名 PUT 地址 */
    private List<ChunkUrl> chunks;

    /** 是否需要上传（false 表示秒传命中或已全部传完，可直接 complete） */
    private Boolean needUpload;

    /** 是否秒传命中 */
    private Boolean fast;

    /** 秒传命中时为已有文件资产ID */
    private Long fileId;

    /** 秒传命中时可直接使用的文件地址 */
    private String fileUrl;

    /** 预签名地址有效期（秒） */
    private Integer expiresInSeconds;

    /** 上传任务过期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;

    /**
     * 单个分片的上传指令
     */
    @Data
    public static class ChunkUrl implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 分片序号（从1开始） */
        private Integer chunkNumber;

        /** 该分片的预签名 PUT 地址 */
        private String uploadUrl;
    }
}
