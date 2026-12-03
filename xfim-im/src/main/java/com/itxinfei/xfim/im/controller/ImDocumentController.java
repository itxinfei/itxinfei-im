package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.document.ImDocumentCommentRequest;
import com.itxinfei.xfim.im.dto.document.ImDocumentCreateRequest;
import com.itxinfei.xfim.im.dto.document.ImDocumentShareRequest;
import com.itxinfei.xfim.im.dto.document.ImDocumentUpdateRequest;
import com.itxinfei.xfim.im.service.ImDocumentService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.document.ImDocumentCommentVO;
import com.itxinfei.xfim.im.vo.document.ImDocumentVersionVO;
import com.itxinfei.xfim.im.vo.document.ImDocumentVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 文档控制器
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/document")
public class ImDocumentController {

    private static final Logger log = LoggerFactory.getLogger(ImDocumentController.class);

    private final ImDocumentService documentService;

    /**
     * 构造器注入依赖
     *
     * @param documentService 文档服务
     */
    public ImDocumentController(ImDocumentService documentService) {
        this.documentService = documentService;
    }

    /**
     * 创建文档
     *
     * @param request 创建请求
     * @return 文档ID
     */
    
    @PostMapping("/create")
    public Result<Long> createDocument(@Valid @RequestBody ImDocumentCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long documentId = documentService.createDocument(request, userId);
        return Result.success("创建成功", documentId);
    }

    /**
     * 更新文档
     *
     * @param request 更新请求
     * @return 是否成功
     */
    
    @PutMapping("/update")
    public Result<Void> updateDocument(@Valid @RequestBody ImDocumentUpdateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.updateDocument(request, userId);
        return Result.success("更新成功");
    }

    /**
     * 删除文档（移到回收站）
     *
     * @param documentId 文档ID
     * @return 是否成功
     */
    
    @DeleteMapping("/{documentId}")
    public Result<Void> deleteDocument(@PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.deleteDocument(documentId, userId);
        return Result.success("删除成功");
    }

    /**
     * 永久删除文档
     *
     * @param documentId 文档ID
     * @return 是否成功
     */
    
    @DeleteMapping("/{documentId}/permanent")
    public Result<Void> permanentlyDeleteDocument(@PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.permanentlyDeleteDocument(documentId, userId);
        return Result.success("永久删除成功");
    }

    /**
     * 恢复文档
     *
     * @param documentId 文档ID
     * @return 是否成功
     */
    
    @PostMapping("/{documentId}/restore")
    public Result<Void> restoreDocument(@PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.restoreDocument(documentId, userId);
        return Result.success("恢复成功");
    }

    /**
     * 获取文档详情
     *
     * @param documentId 文档ID
     * @return 文档详情
     */
    
    @GetMapping("/{documentId}")
    public Result<ImDocumentVO> getDocument(@PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImDocumentVO document = documentService.getDocument(documentId, userId);
        return Result.success(document);
    }

    /**
     * 获取文档列表
     *
     * @param type 类型（all=全部, my=我的, shared=共享, starred=收藏, trash=回收站）
     * @return 文档列表
     */
    
    @GetMapping("/list")
    public Result<List<ImDocumentVO>> getDocuments(
            @RequestParam(defaultValue = "all") String type) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImDocumentVO> documents = documentService.getUserDocuments(userId, type);
        return Result.success(documents);
    }

    /**
     * 搜索文档
     *
     * @param keyword 关键词
     * @return 搜索结果
     */
    
    @GetMapping("/search")
    public Result<List<ImDocumentVO>> searchDocuments(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImDocumentVO> documents = documentService.searchDocuments(userId, keyword);
        return Result.success(documents);
    }

    /**
     * 收藏/取消收藏文档
     *
     * @param documentId 文档ID
     * @param starred 是否收藏
     * @return 是否成功
     */
    
    @PostMapping("/{documentId}/star")
    public Result<Void> toggleStar(@PathVariable Long documentId,
                                    @RequestParam Boolean starred) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.toggleStar(documentId, userId, starred);
        return Result.success(starred ? "收藏成功" : "取消收藏成功");
    }

    /**
     * 分享文档
     *
     * @param request 分享请求
     * @return 是否成功
     */
    
    @PostMapping("/share")
    public Result<Void> shareDocument(@Valid @RequestBody ImDocumentShareRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.shareDocument(request, userId);
        return Result.success("分享成功");
    }

    /**
     * 取消分享
     *
     * @param documentId 文档ID
     * @param targetUserId 目标用户ID
     * @return 是否成功
     */
    
    @DeleteMapping("/share/{documentId}/{targetUserId}")
    public Result<Void> unshareDocument(@PathVariable Long documentId,
                                         @PathVariable Long targetUserId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.unshareDocument(documentId, targetUserId, userId);
        return Result.success("取消分享成功");
    }

    /**
     * 添加评论
     *
     * @param request 评论请求
     * @return 评论ID
     */
    
    @PostMapping("/comment")
    public Result<Long> addComment(@Valid @RequestBody ImDocumentCommentRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long commentId = documentService.addComment(request, userId);
        return Result.success("评论成功", commentId);
    }

    /**
     * 删除评论
     *
     * @param commentId 评论ID
     * @return 是否成功
     */
    
    @DeleteMapping("/comment/{commentId}")
    public Result<Void> deleteComment(@PathVariable Long commentId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.deleteComment(commentId, userId);
        return Result.success("删除成功");
    }

    /**
     * 获取文档评论列表
     *
     * @param documentId 文档ID
     * @return 评论列表
     */
    
    @GetMapping("/{documentId}/comments")
    public Result<List<ImDocumentCommentVO>> getDocumentComments(
            @PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImDocumentCommentVO> comments = documentService.getDocumentComments(documentId, userId);
        return Result.success(comments);
    }

    /**
     * 获取文档版本历史
     *
     * @param documentId 文档ID
     * @return 版本列表
     */
    
    @GetMapping("/{documentId}/versions")
    public Result<List<ImDocumentVersionVO>> getDocumentVersions(
            @PathVariable Long documentId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImDocumentVersionVO> versions = documentService.getDocumentVersions(documentId, userId);
        return Result.success(versions);
    }

    /**
     * 恢复到指定版本
     *
     * @param documentId 文档ID
     * @param versionId 版本ID
     * @return 是否成功
     */
    
    @PostMapping("/{documentId}/versions/{versionId}/restore")
    public Result<Void> restoreVersion(@PathVariable Long documentId,
                                       @PathVariable Long versionId) {
        Long userId = SecurityUtils.getLoginUserId();
        documentService.restoreVersion(documentId, versionId, userId);
        return Result.success("版本恢复成功");
    }
}

