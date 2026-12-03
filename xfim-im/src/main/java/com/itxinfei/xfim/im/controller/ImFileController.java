package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.service.ImFileService;
import com.itxinfei.xfim.im.service.ImObjectStorageService;
import com.itxinfei.xfim.im.service.ImUserService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.xfim.im.vo.file.ImFileVO;
import com.itxinfei.xfim.framework.web.service.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * 文件控制器
 * 提供文件上传、下载、分享等核心IM功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/file")
public class ImFileController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ImFileController.class);

    private final ImFileService imFileService;

    private final TokenService tokenService;

    private final ImUserService imUserService;

    private final ImObjectStorageService objectStorage;

    private final com.itxinfei.xfim.im.mapper.ImMessageMapper imMessageMapper;

    private final com.itxinfei.xfim.im.security.ImConversationAccessHelper conversationAccessHelper;

    /**
     * 构造器注入依赖
     *
     * @param imFileService 文件服务
     * @param tokenService Token服务（若依）
     * @param imUserService 用户服务
     * @param objectStorage 对象存储（local / minio）
     */
    public ImFileController(ImFileService imFileService, TokenService tokenService, ImUserService imUserService,
            ImObjectStorageService objectStorage,
            com.itxinfei.xfim.im.mapper.ImMessageMapper imMessageMapper,
            com.itxinfei.xfim.im.security.ImConversationAccessHelper conversationAccessHelper) {
        this.imFileService = imFileService;
        this.tokenService = tokenService;
        this.imUserService = imUserService;
        this.objectStorage = objectStorage;
        this.imMessageMapper = imMessageMapper;
        this.conversationAccessHelper = conversationAccessHelper;
    }

    /**
     * 文件访问校验：fileId 是自增可枚举的，不能只凭登录态就放行下载/预览。
     * 判定口径：上传者本人 → 放行；否则必须能作为「引用该文件的未删除消息」所在会话的有效成员。
     * 没有任何消息引用（如临时上传、头像）时只有上传者本人可访问。
     *
     * @param fileId   文件ID
     * @param userId   当前用户
     * @param uploader 上传者
     */
    private void assertFileAccessible(Long fileId, Long userId, Long uploader) {
        if (userId != null && userId.equals(uploader)) {
            return;
        }
        List<com.itxinfei.xfim.im.domain.ImMessage> refs = imMessageMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.itxinfei.xfim.im.domain.ImMessage>()
                        .eq(com.itxinfei.xfim.im.domain.ImMessage::getFileId, fileId)
                        .eq(com.itxinfei.xfim.im.domain.ImMessage::getIsDeleted, 0));
        if (refs == null || refs.isEmpty()) {
            throw new BusinessException(403, "无权访问此文件");
        }
        for (com.itxinfei.xfim.im.domain.ImMessage ref : refs) {
            if (ref.getConversationId() != null && conversationAccessHelper.isMember(userId, ref.getConversationId())) {
                return;
            }
        }
        throw new BusinessException(403, "无权访问此文件");
    }

    /**
     * 上传文件
     * 上传文件到服务器并返回文件信息
     *
     * @param file 上传的文件
     * @return 上传结果，包含文件信息
     */
    
    @PostMapping("/upload")
    public Result<ImFileVO> uploadFile(@RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getLoginUserId();
        if (file == null || file.isEmpty()) {
            return Result.fail("文件不能为空");
        }

        ImFileVO fileVO = imFileService.uploadFile(file, userId);
        return Result.success("上传成功", fileVO);
    }

    /**
     * 初始化客户端直传（预签名 PUT 直传对象存储，md5 命中则秒传）
     *
     * @param fileName    原始文件名
     * @param fileSize    字节数
     * @param contentType MIME
     * @param md5         文件 md5（用于秒传，可选）
     * @return fast=true 时返回可读地址；否则返回 uploadUrl（PUT 直传后调 confirm）
     */
    @PostMapping("/direct-upload/init")
    public Result<com.itxinfei.xfim.im.vo.file.ImFileDirectUploadVO> initDirectUpload(
            @RequestParam String fileName,
            @RequestParam(required = false) Long fileSize,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String md5) {
        Long userId = SecurityUtils.getLoginUserId();
        return Result.success(imFileService.initDirectUpload(fileName, fileSize, contentType, md5, userId));
    }

    /**
     * 客户端直传完成确认
     *
     * @param fileId 文件ID
     */
    @PostMapping("/direct-upload/confirm/{fileId}")
    public Result<ImFileVO> confirmDirectUpload(@PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();
        return Result.success(imFileService.confirmDirectUpload(fileId, userId));
    }

    /**
     * 批量上传文件
     * 批量上传多个文件
     *
     * @param files 上传的文件列表
     * @return 上传结果，包含文件信息列表
     */
    
    @PostMapping("/upload/batch")
    public Result<List<ImFileVO>> uploadFiles(@RequestParam("files") List<MultipartFile> files) {
        Long userId = SecurityUtils.getLoginUserId();
        if (files == null || files.isEmpty()) {
            return Result.fail("文件列表不能为空");
        }

        List<ImFileVO> fileVOList = imFileService.uploadFiles(files, userId);
        return Result.success("批量上传成功", fileVOList);
    }

    /**
     * 下载文件
     * 根据文件ID下载文件
     *
     * @param fileId   文件ID
     * @param response HTTP响应对象
     */
    
    @GetMapping("/download/{fileId}")
    public void downloadFile(@PathVariable Long fileId,
            @RequestParam(required = false) String token,
            HttpServletResponse response) throws Exception {
        // 从token参数中获取用户信息（用于文件下载时的JWT验证）
        Long userId;
        if (token != null && !token.isEmpty()) {
            userId = getUserIdFromToken(token);
        } else {
            userId = SecurityUtils.getLoginUserId();
        }

        ImFileVO fileVO = imFileService.getFileById(fileId);
        if (fileVO == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 归属校验：上传者本人，或该文件被引用消息所在会话的有效成员
        assertFileAccessible(fileId, userId, fileVO.getUploaderId());

        String objectKey = normalizeKey(fileVO.getFilePath());
        if (!objectStorage.exists(objectKey)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 设置响应头
        response.setContentType("application/octet-stream");
        String fileName = fileVO.getFileName().replaceAll("[\r\n]", "");
        String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
        if (fileVO.getFileSize() != null) {
            response.setContentLengthLong(fileVO.getFileSize());
        }

        // 更新下载次数
        imFileService.downloadFile(fileId, userId);

        // 输出文件到响应流
        try (InputStream in = objectStorage.get(objectKey);
                OutputStream os = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            os.flush();
        } catch (IOException e) {
            LOGGER.error("文件下载失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 按路径下载文件
     * 支持头像等直接路径访问，如: /api/im/file/download/avatar/2026/01/24/xxx.png
     *
     * @param fileType 文件类型目录，如avatar、document等
     * @param year     年份
     * @param month    月份
     * @param day      日期
     * @param fileName 文件名
     * @param token    JWT token用于认证
     * @param response HTTP响应对象
     */
    
    @GetMapping("/download/{fileType}/{year}/{month}/{day}/{fileName}")
    public void downloadFileByPath(@PathVariable String fileType,
            @PathVariable String year,
            @PathVariable String month,
            @PathVariable String day,
            @PathVariable String fileName,
            @RequestParam(required = false) String token,
            HttpServletResponse response) throws Exception {
        // 验证token
        if (token != null && !token.isEmpty()) {
            getUserIdFromToken(token);
        } else {
            // 如果没有token，尝试从SecurityContext获取
            try {
                SecurityUtils.getLoginUserId();
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        }

        // 构建对象键并进行安全检查（normalizeKey 去掉前导斜杠并拦截越界路径）
        String objectKey = normalizeKey(fileType + "/" + year + "/" + month + "/" + day + "/" + fileName);
        if (!objectStorage.exists(objectKey)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 设置响应头
        String contentType = getContentType(fileName);
        response.setContentType(contentType);

        // 如果是图片文件，设置为内联显示；其他文件设置为下载
        String cleanFileName = fileName.replaceAll("[\r\n]", "");
        String encodedName = URLEncoder.encode(cleanFileName, "UTF-8").replaceAll("\\+", "%20");
        if (isImageFile(fileName)) {
            response.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + encodedName);
        } else {
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedName);
        }

        // 输出文件到响应流
        try (InputStream in = objectStorage.get(objectKey);
                OutputStream os = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            os.flush();
        } catch (IOException e) {
            LOGGER.error("文件下载失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取文件预览URL
     * 根据文件ID获取文件预览URL
     *
     * @param fileId 文件ID
     * @return 文件预览URL
     */
    
    @GetMapping("/preview/{fileId}")
    public Result<String> getFilePreviewUrl(@PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();

        ImFileVO fileVO = imFileService.getFileById(fileId);
        if (fileVO == null) {
            return Result.fail("文件不存在");
        }

        // 预览返回的是可直接访问的签名 URL，等同下载，必须做同样的归属校验
        assertFileAccessible(fileId, userId, fileVO.getUploaderId());

        // 不能写 Result.success(url)：String 实参会命中 success(String msg) 重载，地址被当成提示语，data 为空
        return Result.success("预览地址获取成功", fileVO.getFileUrl());
    }

    /**
     * 获取文件详情
     * 根据文件ID获取文件详细信息
     *
     * @param fileId 文件ID
     * @return 文件详细信息
     */
    
    @GetMapping("/{fileId}")
    public Result<ImFileVO> getFileById(@PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImFileVO fileVO = imFileService.getFileById(fileId);
        // 校验文件所有权：只有文件上传者可以查看详情
        if (fileVO != null && !userId.equals(fileVO.getUploaderId())) {
            // 管理员除外
            String role = SecurityUtils.getLoginUserRole();
            boolean isAdmin = "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
            if (!isAdmin) {
                throw new BusinessException(403, "无权查看此文件");
            }
        }
        return Result.success(fileVO);
    }

    /**
     * 删除文件
     * 删除指定的文件
     *
     * @param fileId 文件ID
     * @return 删除结果
     */
    
    @DeleteMapping("/{fileId}")
    public Result<Void> deleteFile(@PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();

        imFileService.deleteFile(fileId, userId);
        return Result.success("删除成功");
    }

    /**
     * 批量删除文件
     * 批量删除多个文件
     *
     * @param fileIds 文件ID列表
     * @return 删除结果
     */
    
    @DeleteMapping("/batch")
    public Result<Void> batchDeleteFiles(@RequestBody @jakarta.validation.constraints.Size(max = 100) List<Long> fileIds) {
        Long userId = SecurityUtils.getLoginUserId();
        imFileService.batchDeleteFiles(fileIds, userId);
        return Result.success("批量删除成功");
    }

    /**
     * 获取用户文件列表
     * 获取当前用户的文件列表
     *
     * @param fileType 文件类型
     * @return 文件列表
     */
    
    @GetMapping("/list")
    public Result<List<ImFileVO>> getFileList(@RequestParam(required = false) String fileType) {
        Long userId = SecurityUtils.getLoginUserId();

        List<ImFileVO> fileVOList = imFileService.getFileList(userId, fileType);
        return Result.success(fileVOList);
    }

    /**
     * 获取文件统计信息
     * 获取文件存储统计信息
     *
     * @return 文件统计信息
     */
    
    @GetMapping("/statistics")
    public Result<ImFileStatisticsVO> getStatistics() {
        ImFileStatisticsVO statistics = imFileService.getStorageStatistics();
        return Result.success(statistics);
    }

    /**
     * 从 token 中解析用户ID（若依 TokenService）
     *
     * @param token 令牌
     * @return 用户ID
     */
    private Long getUserIdFromToken(String token) {
        try {
            String username = tokenService.getUsernameFromToken(token);
            if (username == null) {
                throw new RuntimeException("Token解析失败或已过期");
            }
            com.itxinfei.xfim.common.core.domain.entity.SysUser user = imUserService.findByUsername(username);
            if (user == null) {
                throw new RuntimeException("用户不存在");
            }
            return user.getUserId();
        } catch (Exception e) {
            LOGGER.error("解析JWT token失败", e);
            throw new RuntimeException("无效的token");
        }
    }

    /**
     * 根据文件扩展名获取Content-Type
     *
     * @param fileName 文件名
     * @return Content-Type
     */
    /**
     * 对象键规范化：统一分隔符、去掉前导斜杠、拦截 .. 越界路径
     */
    private String normalizeKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            throw new BusinessException("非法文件路径");
        }
        String key = rawKey.replace('\\', '/');
        while (key.startsWith("/")) {
            key = key.substring(1);
        }
        for (String segment : key.split("/")) {
            if ("..".equals(segment)) {
                throw new BusinessException("非法文件路径");
            }
        }
        return key;
    }

    private String getContentType(String fileName) {
        // 仅根据扩展名判断，避免 Files.probeContentType 的路径遍历风险
        String extension = "";
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            extension = fileName.substring(dotIndex + 1).toLowerCase();
        }
        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "bmp":
                return "image/bmp";
            case "pdf":
                return "application/pdf";
            case "doc":
                return "application/msword";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls":
                return "application/vnd.ms-excel";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "ppt":
                return "application/vnd.ms-powerpoint";
            case "pptx":
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "txt":
                return "text/plain";
            case "csv":
                return "text/csv";
            case "zip":
                return "application/zip";
            case "rar":
                return "application/x-rar-compressed";
            case "7z":
                return "application/x-7z-compressed";
            case "mp4":
                return "video/mp4";
            case "avi":
                return "video/x-msvideo";
            case "mov":
                return "video/quicktime";
            case "wmv":
                return "video/x-ms-wmv";
            case "mp3":
                return "audio/mpeg";
            case "wav":
                return "audio/wav";
            case "ogg":
                return "audio/ogg";
            case "html":
                return "text/html";
            case "css":
                return "text/css";
            case "js":
                return "application/javascript";
            case "json":
                return "application/json";
            case "xml":
                return "application/xml";
            default:
                return "application/octet-stream";
        }
    }

    /**
     * 判断是否为图片文件
     *
     * @param fileName 文件名
     * @return 是否为图片
     */
    private boolean isImageFile(String fileName) {
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        return extension.equals("jpg") || extension.equals("jpeg")
                || extension.equals("png") || extension.equals("gif")
                || extension.equals("webp") || extension.equals("bmp");
    }
}

