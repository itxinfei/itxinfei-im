package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.file.ImFileChunkMergeRequest;
import com.itxinfei.xfim.im.dto.file.ImFileChunkUploadInitRequest;
import com.itxinfei.xfim.im.service.ImFileChunkUploadService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.file.ImFileChunkDirectInitVO;
import com.itxinfei.xfim.im.vo.file.ImFileChunkUploadInitVO;
import com.itxinfei.xfim.im.vo.file.ImFileVO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

/**
 * 分片上传控制器
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/file/chunk")
public class ImFileChunkUploadController {

    private final ImFileChunkUploadService chunkUploadService;

    /**
     * 构造器注入依赖
     *
     * @param chunkUploadService 分片上传服务
     */
    public ImFileChunkUploadController(ImFileChunkUploadService chunkUploadService) {
        this.chunkUploadService = chunkUploadService;
    }

    /**
     * 初始化分片上传
     * 检查文件是否已存在（秒传），创建上传任务和分片记录
     *
     * @param request 初始化请求
     * @return 初始化结果
     * @apiNote 如果文件MD5已存在，则直接返回文件URL（秒传）
     */
    
    @PostMapping("/init")
    public Result<ImFileChunkUploadInitVO> initChunkUpload(
            @Valid @RequestBody ImFileChunkUploadInitRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        ImFileChunkUploadInitVO result = chunkUploadService.initChunkUpload(request, userId);
        return Result.success(result);
    }

    /**
     * 上传分片
     * 上传单个分片文件
     *
     * @param uploadId 上传ID
     * @param chunkNumber 分片序号
     * @param file 分片文件
     * @return 上传结果
     * @apiNote 分片序号从1开始
     */
    
    @PostMapping("/upload")
    public Result<Boolean> uploadChunk(
            @RequestParam("uploadId") String uploadId,
            @RequestParam("chunkNumber") Integer chunkNumber,
            @RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getLoginUserId();
        Boolean result = chunkUploadService.uploadChunk(uploadId, chunkNumber, file, userId);
        return Result.success("分片上传成功", result);
    }

    /**
     * 合并分片
     * 将所有分片合并成完整文件
     *
     * @param request 合并请求
     * @return 文件信息
     * @apiNote 合并完成后会自动删除临时分片文件
     */
    
    @PostMapping("/merge")
    public Result<ImFileVO> mergeChunks(
            @Valid @RequestBody ImFileChunkMergeRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        ImFileVO result = chunkUploadService.mergeChunks(request, userId);
        return Result.success("文件合并成功", result);
    }

    /**
     * 取消分片上传
     * 删除上传记录和临时分片文件
     *
     * @param uploadId 上传ID
     * @return 取消结果
     */
    
    @DeleteMapping("/cancel/{uploadId}")
    public Result<Void> cancelChunkUpload(
            @PathVariable String uploadId) {
        Long userId = SecurityUtils.getLoginUserId();
        chunkUploadService.cancelChunkUpload(uploadId, userId);
        return Result.success("上传已取消");
    }

    /**
     * 暂停分片上传
     *
     * @param uploadId 上传ID
     * @return 暂停结果
     */
    
    @PutMapping("/pause/{uploadId}")
    public Result<Void> pauseChunkUpload(
            @PathVariable String uploadId) {
        Long userId = SecurityUtils.getLoginUserId();
        chunkUploadService.pauseChunkUpload(uploadId, userId);
        return Result.success("上传已暂停");
    }

    /**
     * 恢复分片上传
     * 获取已上传的分片信息
     *
     * @param uploadId 上传ID
     * @return 已上传的分片信息
     */
    
    @PostMapping("/resume/{uploadId}")
    public Result<ImFileChunkUploadInitVO> resumeChunkUpload(
            @PathVariable String uploadId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImFileChunkUploadInitVO result = chunkUploadService.resumeChunkUpload(uploadId, userId);
        return Result.success(result);
    }

    /**
     * 获取上传进度
     *
     * @param uploadId 上传ID
     * @return 进度百分比（0-100）
     */
    
    @GetMapping("/progress/{uploadId}")
    public Result<Integer> getUploadProgress(
            @PathVariable String uploadId) {
        Long userId = SecurityUtils.getLoginUserId();
        Integer progress = chunkUploadService.getUploadProgress(uploadId, userId);
        return Result.success(progress);
    }

    /**
     * 初始化分片直传（预签名 PUT）
     *
     * <p>返回每片分片的预签名地址，客户端直接 PUT 到对象存储，字节不经过应用服务器。
     * md5 命中已有文件直接秒传；带上 resumeUploadId 时按已落桶的分片断点续传。</p>
     *
     * @param request 初始化请求（fileName/fileSize/chunkSize/fileMd5/resumeUploadId）
     * @return 上传任务与各分片地址
     */
    @PostMapping("/direct/init")
    public Result<ImFileChunkDirectInitVO> initDirectChunkUpload(
            @Valid @RequestBody ImFileChunkUploadInitRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        return Result.success(chunkUploadService.initDirectChunkUpload(request, userId));
    }

    /**
     * 查询分片直传进度（断点续传时用于判断还差哪几片）
     *
     * @param uploadId 上传ID
     * @return 已传分片与剩余分片地址
     */
    @GetMapping("/direct/status/{uploadId}")
    public Result<ImFileChunkDirectInitVO> getDirectChunkStatus(
            @PathVariable String uploadId) {
        Long userId = SecurityUtils.getLoginUserId();
        return Result.success(chunkUploadService.getDirectChunkStatus(uploadId, userId));
    }

    /**
     * 合并直传分片
     *
     * @param uploadId 上传ID
     * @param fileMd5  整体 md5（可选，落库后供秒传命中）
     * @return 合并后的文件信息（含 fileId 与签名访问地址）
     */
    @PostMapping("/direct/complete")
    public Result<ImFileVO> completeDirectChunkUpload(
            @RequestParam("uploadId") String uploadId,
            @RequestParam(value = "fileMd5", required = false) String fileMd5) {
        Long userId = SecurityUtils.getLoginUserId();
        return Result.success("文件合并成功",
                chunkUploadService.completeDirectChunkUpload(uploadId, fileMd5, userId));
    }
}

