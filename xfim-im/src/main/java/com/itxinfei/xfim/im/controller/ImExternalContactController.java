package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.domain.ImExternalContact;
import com.itxinfei.xfim.im.domain.ImExternalContactGroup;
import com.itxinfei.xfim.im.dto.contact.ExternalContactCreateRequest;
import com.itxinfei.xfim.im.service.ImExternalContactService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 外部联系人管理控制器
 */

@RestController
@RequestMapping("/api/im/external-contact")
public class ImExternalContactController {

    private final ImExternalContactService externalContactService;

    /**
     * 构造器注入依赖
     *
     * @param externalContactService 外部联系人服务
     */
    public ImExternalContactController(ImExternalContactService externalContactService) {
        this.externalContactService = externalContactService;
    }

    // ==================== 联系人管理 ====================

    /**
     * 创建联系人
     */
    
    @PostMapping
    public Result<Long> createContact(
            @Valid @RequestBody ExternalContactCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long contactId = externalContactService.createContact(request, userId);
        return Result.success("创建成功", contactId);
    }

    /**
     * 更新联系人
     */
    
    @PutMapping("/{contactId}")
    public Result<Void> updateContact(
            @PathVariable Long contactId,
            @Valid @RequestBody ExternalContactCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        externalContactService.updateContact(contactId, request, userId);
        return Result.success("更新成功");
    }

    /**
     * 删除联系人
     */
    
    @DeleteMapping("/{contactId}")
    public Result<Void> deleteContact(
            @PathVariable Long contactId) {
        Long userId = SecurityUtils.getLoginUserId();
        externalContactService.deleteContact(contactId, userId);
        return Result.success("删除成功");
    }

    /**
     * 获取联系人详情
     */
    
    @GetMapping("/{contactId}")
    public Result<ImExternalContact> getContactDetail(
            @PathVariable Long contactId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImExternalContact contact = externalContactService.getContactDetail(contactId, userId);
        return Result.success(contact);
    }

    /**
     * 获取联系人列表
     */
    
    @GetMapping("/list")
    public Result<List<ImExternalContact>> getContactList() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImExternalContact> list = externalContactService.getContactList(userId);
        return Result.success(list);
    }

    /**
     * 获取分组下的联系人列表
     */
    
    @GetMapping("/group/{groupId}")
    public Result<List<ImExternalContact>> getContactsByGroup(
            @PathVariable Long groupId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImExternalContact> list = externalContactService.getContactsByGroup(groupId, userId);
        return Result.success(list);
    }

    /**
     * 获取星标联系人列表
     */
    
    @GetMapping("/starred")
    public Result<List<ImExternalContact>> getStarredContacts() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImExternalContact> list = externalContactService.getStarredContacts(userId);
        return Result.success(list);
    }

    /**
     * 搜索联系人
     */
    
    @GetMapping("/search")
    public Result<List<ImExternalContact>> searchContacts(
            @RequestParam String keyword) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImExternalContact> list = externalContactService.searchContacts(keyword, userId);
        return Result.success(list);
    }

    /**
     * 切换星标状态
     */
    
    @PutMapping("/{contactId}/star")
    public Result<Void> toggleStarred(
            @PathVariable Long contactId) {
        Long userId = SecurityUtils.getLoginUserId();
        externalContactService.toggleStarred(contactId, userId);
        return Result.success("操作成功");
    }

    // ==================== 分组管理 ====================

    /**
     * 创建分组
     */
    
    @PostMapping("/group")
    public Result<Long> createGroup(
            @RequestParam String name) {
        Long userId = SecurityUtils.getLoginUserId();
        Long groupId = externalContactService.createGroup(name, userId);
        return Result.success("创建成功", groupId);
    }

    /**
     * 更新分组
     */
    
    @PutMapping("/group/{groupId}")
    public Result<Void> updateGroup(
            @PathVariable Long groupId,
            @RequestParam String name) {
        Long userId = SecurityUtils.getLoginUserId();
        externalContactService.updateGroup(groupId, name, userId);
        return Result.success("更新成功");
    }

    /**
     * 删除分组
     */
    
    @DeleteMapping("/group/{groupId}")
    public Result<Void> deleteGroup(
            @PathVariable Long groupId) {
        Long userId = SecurityUtils.getLoginUserId();
        externalContactService.deleteGroup(groupId, userId);
        return Result.success("删除成功");
    }

    /**
     * 获取分组列表
     */
    
    @GetMapping("/group/list")
    public Result<List<ImExternalContactGroup>> getGroupList() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImExternalContactGroup> list = externalContactService.getGroupList(userId);
        return Result.success(list);
    }
}

