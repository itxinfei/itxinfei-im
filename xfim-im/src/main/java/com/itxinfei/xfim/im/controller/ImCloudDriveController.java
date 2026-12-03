package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.cloud.ImCloudFileMoveRequest;
import com.itxinfei.xfim.im.dto.cloud.ImCloudFileShareRequest;
import com.itxinfei.xfim.im.dto.cloud.ImCloudFolderCreateRequest;
import com.itxinfei.xfim.im.service.ImCloudDriveService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.cloud.ImCloudFileShareVO;
import com.itxinfei.xfim.im.vo.cloud.ImCloudFileVO;
import com.itxinfei.xfim.im.vo.cloud.ImCloudFolderVO;
import com.itxinfei.xfim.im.vo.cloud.ImCloudStorageQuotaVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 企业云盘控制器
 * 提供文件存储、文件夹管理、文件分享等功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/cloud")
public class ImCloudDriveController {

    private static final Logger log = LoggerFactory.getLogger(ImCloudDriveController.class);

    private final ImCloudDriveService cloudDriveService;

    /**
     * 构造器注入依赖
     *
     * @param cloudDriveService 云盘服务
     */
    public ImCloudDriveController(ImCloudDriveService cloudDriveService) {
        this.cloudDriveService = cloudDriveService;
    }

    // ==================== 文件夹管理 ====================

    /**
     * 创建文件夹
     */
    
    @PostMapping("/folder/create")
    public Result<Long> createFolder(
             @Valid @RequestBody ImCloudFolderCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            Long folderId = cloudDriveService.createFolder(request, userId);
            return Result.success("创建成功", folderId);
        } catch (Exception e) {
            log.error("创建文件夹失败: userId={}", userId, e);
            return Result.fail("创建失败");
        }
    }

    /**
     * 重命名文件夹
     */
    
    @PutMapping("/folder/{folderId}/rename")
    public Result<Void> renameFolder(
             @PathVariable Long folderId,
             @RequestParam String newName) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.renameFolder(folderId, newName, userId);
            return Result.success("重命名成功");
        } catch (Exception e) {
            log.error("重命名文件夹失败: folderId={}, userId={}", folderId, userId, e);
            return Result.fail("重命名失败");
        }
    }

    /**
     * 删除文件夹
     */
    
    @DeleteMapping("/folder/{folderId}")
    public Result<Void> deleteFolder(
             @PathVariable Long folderId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.deleteFolder(folderId, userId);
            return Result.success("已移入回收站");
        } catch (Exception e) {
            log.error("删除文件夹失败: folderId={}, userId={}", folderId, userId, e);
            return Result.fail("删除失败");
        }
    }

    /**
     * 永久删除文件夹
     */
    
    @DeleteMapping("/folder/{folderId}/permanent")
    public Result<Void> permanentlyDeleteFolder(
             @PathVariable Long folderId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.permanentlyDeleteFolder(folderId, userId);
            return Result.success("已永久删除");
        } catch (Exception e) {
            log.error("永久删除文件夹失败: folderId={}, userId={}", folderId, userId, e);
            return Result.fail("删除失败");
        }
    }

    /**
     * 恢复文件夹
     */
    
    @PostMapping("/folder/{folderId}/restore")
    public Result<Void> restoreFolder(
             @PathVariable Long folderId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.restoreFolder(folderId, userId);
            return Result.success("恢复成功");
        } catch (Exception e) {
            log.error("恢复文件夹失败: folderId={}, userId={}", folderId, userId, e);
            return Result.fail("恢复失败");
        }
    }

    /**
     * 获取文件夹列表
     */
    
    @GetMapping("/folder/list")
    public Result<List<ImCloudFolderVO>> getFolderList(
             @RequestParam(defaultValue = "0") Long parentId,
             @RequestParam(defaultValue = "USER") String ownerType) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFolderVO> folders = cloudDriveService.getFolderList(parentId, ownerType, userId);
            return Result.success(folders);
        } catch (Exception e) {
            log.error("获取文件夹列表失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 获取文件夹路径
     */
    
    @GetMapping("/folder/{folderId}/path")
    public Result<List<ImCloudFolderVO>> getFolderPath(
             @PathVariable Long folderId) {
        try {
            List<ImCloudFolderVO> path = cloudDriveService.getFolderPath(folderId);
            return Result.success(path);
        } catch (Exception e) {
            log.error("获取文件夹路径失败: folderId={}", folderId, e);
            return Result.fail("获取失败");
        }
    }

    // ==================== 文件管理 ====================

    /**
     * 上传文件
     */
    
    @PostMapping("/file/upload")
    public Result<ImCloudFileVO> uploadFile(
             @RequestParam(required = false, defaultValue = "0") Long folderId,
             @RequestParam("file") MultipartFile file) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            ImCloudFileVO fileVO = cloudDriveService.uploadFile(folderId, file, userId);
            return Result.success("上传成功", fileVO);
        } catch (Exception e) {
            log.error("上传文件失败: userId={}", userId, e);
            return Result.fail("上传失败");
        }
    }

    /**
     * 批量上传文件
     */
    
    @PostMapping("/file/batch-upload")
    public Result<List<ImCloudFileVO>> uploadFiles(
             @RequestParam(required = false, defaultValue = "0") Long folderId,
             @RequestParam("files") MultipartFile[] files) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFileVO> result = new java.util.ArrayList<>();
            for (MultipartFile file : files) {
                result.add(cloudDriveService.uploadFile(folderId, file, userId));
            }
            return Result.success("上传成功", result);
        } catch (Exception e) {
            log.error("批量上传文件失败: userId={}", userId, e);
            return Result.fail("上传失败");
        }
    }

    /**
     * 重命名文件
     */
    
    @PutMapping("/file/{fileId}/rename")
    public Result<Void> renameFile(
             @PathVariable Long fileId,
             @RequestParam String newName) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.renameFile(fileId, newName, userId);
            return Result.success("重命名成功");
        } catch (Exception e) {
            log.error("重命名文件失败: fileId={}, userId={}", fileId, userId, e);
            return Result.fail("重命名失败");
        }
    }

    /**
     * 删除文件
     */
    
    @DeleteMapping("/file/{fileId}")
    public Result<Void> deleteFile(
             @PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.deleteFile(fileId, userId);
            return Result.success("已移入回收站");
        } catch (Exception e) {
            log.error("删除文件失败: fileId={}, userId={}", fileId, userId, e);
            return Result.fail("删除失败");
        }
    }

    /**
     * 永久删除文件
     */
    
    @DeleteMapping("/file/{fileId}/permanent")
    public Result<Void> permanentlyDeleteFile(
             @PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.permanentlyDeleteFile(fileId, userId);
            return Result.success("已永久删除");
        } catch (Exception e) {
            log.error("永久删除文件失败: fileId={}, userId={}", fileId, userId, e);
            return Result.fail("删除失败");
        }
    }

    /**
     * 恢复文件
     */
    
    @PostMapping("/file/{fileId}/restore")
    public Result<Void> restoreFile(
             @PathVariable Long fileId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.restoreFile(fileId, userId);
            return Result.success("恢复成功");
        } catch (Exception e) {
            log.error("恢复文件失败: fileId={}, userId={}", fileId, userId, e);
            return Result.fail("恢复失败");
        }
    }

    /**
     * 移动文件
     */
    
    @PostMapping("/file/move")
    public Result<Void> moveFiles(
             @Valid @RequestBody ImCloudFileMoveRequest request) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.moveFiles(request, userId);
            return Result.success("移动成功");
        } catch (Exception e) {
            log.error("移动文件失败: userId={}", userId, e);
            return Result.fail("移动失败");
        }
    }

    /**
     * 获取文件列表
     */
    
    @GetMapping("/file/list")
    public Result<List<ImCloudFileVO>> getFileList(
             @RequestParam Long folderId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFileVO> files = cloudDriveService.getFileList(folderId, userId);
            return Result.success(files);
        } catch (Exception e) {
            log.error("获取文件列表失败: folderId={}, userId={}", folderId, userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 搜索文件
     */
    
    @GetMapping("/file/search")
    public Result<List<ImCloudFileVO>> searchFiles(
             @RequestParam String keyword,
             @RequestParam(required = false) String fileType) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFileVO> files = cloudDriveService.searchFiles(keyword, fileType, userId);
            return Result.success(files);
        } catch (Exception e) {
            log.error("搜索文件失败: userId={}, keyword={}", userId, keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 获取最近上传的文件
     */
    
    @GetMapping("/file/recent")
    public Result<List<ImCloudFileVO>> getRecentFiles(
             @RequestParam(defaultValue = "10") Integer limit) {
        Long userId = SecurityUtils.getLoginUserId();
        // 防止恶意请求超大分页
        limit = Math.min(limit, 100);

        try {
            List<ImCloudFileVO> files = cloudDriveService.getRecentFiles(userId, limit);
            return Result.success(files);
        } catch (Exception e) {
            log.error("获取最近文件失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 获取回收站
     */
    
    @GetMapping("/recycle-bin")
    public Result<List<ImCloudFileVO>> getRecycleBin() {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFileVO> files = cloudDriveService.getRecycleBin(userId);
            return Result.success(files);
        } catch (Exception e) {
            log.error("获取回收站失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 从消息保存文件到云盘
     */
    @PostMapping("/file/save-from-message")
    public Result<ImCloudFileVO> saveFromMessage(
            @RequestParam Long messageId,
            @RequestParam(required = false, defaultValue = "0") Long folderId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            ImCloudFileVO vo = cloudDriveService.saveFromMessage(messageId, folderId, userId);
            return Result.success("保存成功", vo);
        } catch (Exception e) {
            log.error("从消息保存文件失败: messageId={}, userId={}", messageId, userId, e);
            return Result.fail("保存失败");
        }
    }

    // ==================== 文件分享 ====================

    /**
     * 创建分享链接
     */
    
    @PostMapping("/share/create")
    public Result<ImCloudFileShareVO> createShare(
             @Valid @RequestBody ImCloudFileShareRequest request) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            ImCloudFileShareVO shareVO = cloudDriveService.createShare(request, userId);
            return Result.success("创建成功", shareVO);
        } catch (Exception e) {
            log.error("创建分享失败: userId={}", userId, e);
            return Result.fail("创建失败");
        }
    }

    /**
     * 取消分享
     */
    
    @DeleteMapping("/share/{shareId}")
    public Result<Void> cancelShare(
             @PathVariable Long shareId) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            cloudDriveService.cancelShare(shareId, userId);
            return Result.success("已取消分享");
        } catch (Exception e) {
            log.error("取消分享失败: shareId={}, userId={}", shareId, userId, e);
            return Result.fail("取消失败");
        }
    }

    /**
     * 获取分享列表
     */
    
    @GetMapping("/share/list")
    public Result<List<ImCloudFileShareVO>> getShareList() {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            List<ImCloudFileShareVO> shares = cloudDriveService.getShareList(userId);
            return Result.success(shares);
        } catch (Exception e) {
            log.error("获取分享列表失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }

    /**
     * 访问分享
     */
    
    @GetMapping("/share/access")
    public Result<ImCloudFileShareVO> accessShare(
             @RequestParam String shareCode,
             @RequestParam(required = false) String password) {
        try {
            ImCloudFileShareVO shareVO = cloudDriveService.accessShare(shareCode, password);
            return Result.success(shareVO);
        } catch (Exception e) {
            log.error("访问分享失败: shareCode={}", shareCode, e);
            return Result.fail("访问失败");
        }
    }

    // ==================== 存储配额 ====================

    /**
     * 获取存储配额
     */
    
    @GetMapping("/quota")
    public Result<ImCloudStorageQuotaVO> getStorageQuota() {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            ImCloudStorageQuotaVO quota = cloudDriveService.getStorageQuota(userId);
            return Result.success(quota);
        } catch (Exception e) {
            log.error("获取存储配额失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }
}

