package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.domain.ImApproval;
import com.itxinfei.xfim.im.domain.ImApprovalTemplate;
import com.itxinfei.xfim.im.service.ImApprovalService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 审批中心控制器
 * 提供审批发起、查询、处理等核心功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/approval")
public class ImApprovalController {

    private final ImApprovalService approvalService;

    /**
     * 构造器注入依赖
     *
     * @param approvalService 审批服务
     */
    public ImApprovalController(ImApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    /**
     * 发起审批
     * 创建新的审批申请
     *
     * @param templateId 审批模板ID
     * @param title 审批标题
     * @param formData 表单数据
     * @return 创建结果，包含审批ID
     */
    
    @PostMapping("/create")
    public Result<Long> createApproval(@RequestParam Long templateId,
                                      @RequestParam String title,
                                      @RequestBody Map<String, Object> formData) {
        Long userId = SecurityUtils.getLoginUserId();
        Long approvalId = approvalService.createApproval(templateId, title, formData, userId);
        return Result.success("提交成功", approvalId);
    }

    /**
     * 获取审批详情
     * 根据审批ID获取审批详细信息
     *
     * @param id 审批ID
     * @return 审批详情
     */
    
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getDetail(@PathVariable Long id) {
        Map<String, Object> detail = approvalService.getApprovalDetail(id);
        return Result.success(detail);
    }

    /**
     * 获取待我审批列表
     * 获取需要当前用户审批的审批列表
     *
     * @return 待审批列表
     */
    
    @GetMapping("/pending")
    public Result<List<ImApproval>> getPendingApprovals() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImApproval> list = approvalService.getPendingApprovals(userId);
        return Result.success(list);
    }

    /**
     * 获取我发起的审批列表
     * 获取当前用户发起的审批列表
     *
     * @return 我发起的审批列表
     */
    
    @GetMapping("/my")
    public Result<List<ImApproval>> getMyApprovals() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImApproval> list = approvalService.getMyApprovals(userId);
        return Result.success(list);
    }

    /**
     * 获取我已审批列表
     * 获取当前用户已经审批的审批列表
     *
     * @return 我已审批的审批列表
     */
    
    @GetMapping("/processed")
    public Result<List<ImApproval>> getProcessedApprovals() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImApproval> list = approvalService.getProcessedApprovals(userId);
        return Result.success(list);
    }

    /**
     * 通过审批
     * 批准指定的审批申请
     *
     * @param id 审批ID
     * @param comment 审批意见
     * @return 操作结果
     */
    
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id,
                               @RequestParam(required = false) String comment) {
        Long userId = SecurityUtils.getLoginUserId();
        approvalService.processApproval(id, "APPROVE", comment, userId);
        return Result.success("已通过");
    }

    /**
     * 驳回审批
     * 驳回指定的审批申请
     *
     * @param id 审批ID
     * @param comment 审批意见
     * @return 操作结果
     */
    
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id,
                              @RequestParam String comment) {
        Long userId = SecurityUtils.getLoginUserId();
        approvalService.processApproval(id, "REJECT", comment, userId);
        return Result.success("已驳回");
    }

    /**
     * 撤回审批
     * 撤回当前用户发起的审批申请
     *
     * @param id 审批ID
     * @return 操作结果
     */
    
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        Long userId = SecurityUtils.getLoginUserId();
        approvalService.cancelApproval(id, userId);
        return Result.success("已撤回");
    }

    /**
     * 转交审批
     * 将当前审批转交给其他用户处理
     *
     * @param id 审批ID
     * @param toUserId 转交给的用户ID
     * @return 操作结果
     */
    
    @PostMapping("/{id}/transfer")
    public Result<Void> transfer(@PathVariable Long id,
                                 @RequestParam Long toUserId) {
        Long userId = SecurityUtils.getLoginUserId();
        approvalService.transferApproval(id, toUserId, userId);
        return Result.success("已转交");
    }

    /**
     * 委托审批
     * 将当前审批委托给其他用户协助处理（两人均可审批）
     *
     * @param id 审批ID
     * @param toUserId 委托给的用户ID
     * @return 操作结果
     */
    
    @PostMapping("/{id}/delegate")
    public Result<Void> delegate(@PathVariable Long id,
                                @RequestParam Long toUserId) {
        Long userId = SecurityUtils.getLoginUserId();
        approvalService.delegateApproval(id, toUserId, userId);
        return Result.success("已委托");
    }

    /**
     * 获取审批模板列表
     * 获取所有审批模板
     *
     * @return 审批模板列表
     */
    
    @GetMapping("/templates")
    public Result<List<ImApprovalTemplate>> getTemplates() {
        List<ImApprovalTemplate> list = approvalService.getTemplates();
        return Result.success(list);
    }

    /**
     * 获取启用的审批模板列表
     * 获取所有启用状态的审批模板
     *
     * @return 启用的审批模板列表
     */
    
    @GetMapping("/templates/active")
    public Result<List<ImApprovalTemplate>> getActiveTemplates() {
        List<ImApprovalTemplate> list = approvalService.getActiveTemplates();
        return Result.success(list);
    }
}

