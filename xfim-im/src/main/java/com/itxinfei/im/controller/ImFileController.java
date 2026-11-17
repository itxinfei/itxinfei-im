package com.itxinfei.im.controller;

import com.itxinfei.common.core.domain.entity.SysUser;

import com.itxinfei.im.common.Result;
import com.itxinfei.im.exception.BusinessException;
import com.itxinfei.im.service.ImFileService;
import com.itxinfei.im.service.ImUserService;
import com.itxinfei.im.util.SecurityUtils;
import com.itxinfei.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.im.vo.file.ImFileVO;
import com.itxinfei.framework.web.service.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${file.upload.path}")
    private String uploadPath;

    /**
     * 构造器注入依赖
     *
     * @param imFileService 文件服务
     * @param tokenService Token服务（若依）
     * @param imUserService 用户服务
     */
    public ImFileController(ImFileService imFileService, TokenService tokenService, ImUserService imUserService) {
        this.imFileService = imFileService;
        this.tokenService = tokenService;
        this.imUserService = imUserService;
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

        // 构建文件完整路径并进行路径安全检查
        String filePath = uploadPath + fileVO.getFilePath();
        File file = new File(filePath);
        
        // 防止路径遍历攻击：获取规范化的绝对路径并验证
        try {
            File canonicalFile = file.getCanonicalFile();
            File canonicalUploadPath = new File(uploadPath).getCanonicalFile();
            if (!canonicalFile.getPath().startsWith(canonicalUploadPath.getPath())) {
                LOGGER.warn("路径遍历攻击尝试: filePath={}", filePath);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        } catch (IOException e) {
            LOGGER.error("路径验证失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        if (!file.exists()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 设置响应头
        response.setContentType("application/octet-stream");
        String fileName = fileVO.getFileName().replaceAll("[\r\n]", "");
        String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
        response.setContentLengthLong(file.length());

        // 更新下载次数
        imFileService.downloadFile(fileId, userId);

        // 输出文件到响应流
        try (FileInputStream fis = new FileInputStream(file);
                OutputStream os = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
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

        // 构建文件路径并进行路径安全检查
        String relativePath = "/" + fileType + "/" + year + "/" + month + "/" + day + "/" + fileName;
        String filePath = uploadPath + relativePath;
        File file = new File(filePath);
        
        // 防止路径遍历攻击
        try {
            File canonicalFile = file.getCanonicalFile();
            File canonicalUploadPath = new File(uploadPath).getCanonicalFile();
            if (!canonicalFile.getPath().startsWith(canonicalUploadPath.getPath())) {
                LOGGER.warn("路径遍历攻击尝试: filePath={}", filePath);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        } catch (IOException e) {
            LOGGER.error("路径验证失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        if (!file.exists()) {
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

        response.setContentLengthLong(file.length());

        // 输出文件到响应流
        try (FileInputStream fis = new FileInputStream(file);
                OutputStream os = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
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
        // 验证登录但不使用ID
        SecurityUtils.getLoginUserId();

        ImFileVO fileVO = imFileService.getFileById(fileId);
        if (fileVO == null) {
            return Result.fail("文件不存在");
        }

        return Result.success(fileVO.getFileUrl());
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
            com.itxinfei.common.core.domain.entity.SysUser user = imUserService.findByUsername(username);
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

