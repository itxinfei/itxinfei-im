package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.search.GlobalSearchRequest;
import com.itxinfei.xfim.im.service.ImGlobalSearchService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.search.GlobalSearchResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 全局搜索控制器
 * 提供跨模块的统一搜索功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/search")
public class ImGlobalSearchController {

    private static final Logger log = LoggerFactory.getLogger(ImGlobalSearchController.class);

    private final ImGlobalSearchService globalSearchService;

    /**
     * 构造器注入依赖
     *
     * @param globalSearchService 全局搜索服务
     */
    public ImGlobalSearchController(ImGlobalSearchService globalSearchService) {
        this.globalSearchService = globalSearchService;
    }

    /**
     * 全局搜索
     * 根据关键词搜索消息、联系人、群组、文件、工作台内容
     *
     * @param request 搜索请求
     * @return 搜索结果
     */
    
    @PostMapping("/global")
    public Result<GlobalSearchResultVO> globalSearch(
            @Valid @RequestBody GlobalSearchRequest request) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            // 记录搜索日志
            log.info("全局搜索: userId={}, keyword={}, type={}",
                userId, request.getKeyword(), request.getSearchType());

            GlobalSearchResultVO result = globalSearchService.globalSearch(request, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("全局搜索失败: keyword={}", request.getKeyword(), e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 搜索消息
     *
     * @param keyword 搜索关键词
     * @return 消息搜索结果
     */
    
    @GetMapping("/messages")
    public Result<GlobalSearchResultVO> searchMessages(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            GlobalSearchResultVO result = globalSearchService.searchMessages(keyword, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索消息失败: keyword={}", keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 搜索联系人
     *
     * @param keyword 搜索关键词
     * @return 联系人搜索结果
     */
    
    @GetMapping("/contacts")
    public Result<GlobalSearchResultVO> searchContacts(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            GlobalSearchResultVO result = globalSearchService.searchContacts(keyword, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索联系人失败: keyword={}", keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 搜索群组
     *
     * @param keyword 搜索关键词
     * @return 群组搜索结果
     */
    
    @GetMapping("/groups")
    public Result<GlobalSearchResultVO> searchGroups(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            GlobalSearchResultVO result = globalSearchService.searchGroups(keyword, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索群组失败: keyword={}", keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 搜索文件
     *
     * @param keyword 搜索关键词
     * @return 文件搜索结果
     */
    
    @GetMapping("/files")
    public Result<GlobalSearchResultVO> searchFiles(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            GlobalSearchResultVO result = globalSearchService.searchFiles(keyword, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索文件失败: keyword={}", keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 搜索工作台内容
     *
     * @param keyword 搜索关键词
     * @return 工作台内容搜索结果
     */
    
    @GetMapping("/workbench")
    public Result<GlobalSearchResultVO> searchWorkbench(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            GlobalSearchResultVO result = globalSearchService.searchWorkbench(keyword, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("搜索工作台内容失败: keyword={}", keyword, e);
            return Result.fail("搜索失败");
        }
    }

    /**
     * 获取热门搜索
     * 返回当前用户最近搜索的关键词
     *
     * @return 热门搜索关键词列表
     */
    
    @GetMapping("/hot-keywords")
    public Result<java.util.List<String>> getHotKeywords() {
        Long userId = SecurityUtils.getLoginUserId();

        try {
            java.util.List<String> hotKeywords = globalSearchService.getHotKeywords(userId);
            return Result.success(hotKeywords);
        } catch (Exception e) {
            log.error("获取热门搜索失败: userId={}", userId, e);
            return Result.fail("获取失败");
        }
    }
}

