package com.itxinfei.im.controller.admin;

import com.itxinfei.im.common.Result;
import com.itxinfei.im.constant.UserRole;
import com.itxinfei.im.domain.ImUser;
import com.itxinfei.im.dto.admin.ImUserBatchImportRequest;
import com.itxinfei.im.mapper.ImUserMapper;
import com.itxinfei.im.service.ImUserService;
import com.itxinfei.im.util.SecurityUtils;
import com.itxinfei.im.vo.admin.BatchOperationResult;
import com.itxinfei.im.vo.user.ImUserVO;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理员 - 用户管理控制器
 * 提供用户管理、状态修改、角色管理等管理员功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_SUPER_ADMIN')")
public class ImUserAdminController {

    private final ImUserService imUserService;
    private final ImUserMapper imUserMapper;

    /**
     * 构造器注入依赖
     *
     * @param imUserService 用户服务
     * @param imUserMapper 用户 Mapper
     */
    public ImUserAdminController(ImUserService imUserService, ImUserMapper imUserMapper) {
        this.imUserService = imUserService;
        this.imUserMapper = imUserMapper;
    }

    /**
     * 获取用户列表（分页）
     *
     * @param keyword 搜索关键词
     * @param role    角色筛选
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @return 用户列表
     */
    
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "20") Integer pageSize) {

        // 构建查询条件
        ImUser queryUser = new ImUser();
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryUser.setUsername(keyword);
        }
        if (role != null && !role.trim().isEmpty()) {
            queryUser.setRole(role);
        }

        // 计算偏移量
        int offset = (pageNum - 1) * pageSize;

        // 分页查询
        List<ImUser> users = imUserMapper.selectImUserListWithPagination(queryUser, offset, pageSize);
        int total = imUserMapper.selectImUserCount(queryUser);

        // 转换为 VO
        List<ImUserVO> voList = new java.util.ArrayList<>();
        for (ImUser user : users) {
            ImUserVO vo = new ImUserVO();
            BeanUtils.copyProperties(user, vo);
            voList.add(vo);
        }

        // 返回结果
        Map<String, Object> data = new HashMap<>();
        data.put("list", voList);
        data.put("total", total);
        data.put("pageNum", pageNum);
        data.put("pageSize", pageSize);
        data.put("pages", (total + pageSize - 1) / pageSize);

        return Result.success(data);
    }

    /**
     * 获取用户详情
     *
     * @param id 用户 ID
     * @return 用户详情
     */
    
    @GetMapping("/{id}")
    public Result<ImUserVO> getById(@PathVariable Long id) {
        ImUser user = imUserMapper.selectImUserById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        ImUserVO vo = new ImUserVO();
        BeanUtils.copyProperties(user, vo);
        return Result.success(vo);
    }

    /**
     * 修改用户状态
     *
     * @param id     用户 ID
     * @param status 状态：0=禁用，1=启用
     * @return 操作结果
     */
    
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        ImUser user = imUserMapper.selectImUserById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        user.setStatus(status);
        imUserMapper.updateImUser(user);
        return Result.success("状态修改成功");
    }

    /**
     * 修改用户角色
     *
     * @param id   用户 ID
     * @param role 角色：USER/ADMIN/SUPER_ADMIN
     * @return 操作结果
     */
    
    @PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
    @PutMapping("/{id}/role")
    public Result<Void> updateRole(@PathVariable Long id, @RequestParam String role) {
        if (!UserRole.USER.equals(role) && !UserRole.ADMIN.equals(role) && !UserRole.SUPER_ADMIN.equals(role)) {
            return Result.fail("无效的角色");
        }
        ImUser user = imUserMapper.selectImUserById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        user.setRole(role);
        imUserMapper.updateImUser(user);
        return Result.success("角色修改成功");
    }

    /**
     * 删除用户
     *
     * @param id 用户 ID
     * @return 操作结果
     */
    
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        // 防止管理员删除自己
        Long currentUserId = SecurityUtils.getLoginUserId();
        if (id.equals(currentUserId)) {
            return Result.fail("不能删除自己的账号");
        }
        ImUser user = imUserMapper.selectImUserById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        imUserMapper.deleteImUserById(id);
        return Result.success("删除成功");
    }

    /**
     * 批量删除用户
     *
     * @param ids 用户 ID 列表
     * @return 批量操作结果
     */
    
    @DeleteMapping("/batch")
    public Result<BatchOperationResult> batchDelete(@RequestBody List<Long> ids) {
        BatchOperationResult result = new BatchOperationResult();

        // 批量查询存在的用户
        List<ImUser> existingUsers = imUserMapper.selectImUserListByIds(ids);
        List<Long> existingIds = existingUsers.stream().map(ImUser::getId).collect(Collectors.toList());

        // 标记不存在的用户
        for (Long id : ids) {
            if (!existingIds.contains(id)) {
                result.addFailedItem(id, "用户不存在");
            }
        }

        // 批量删除存在的用户
        if (!existingIds.isEmpty()) {
            imUserService.batchDeleteUsers(existingIds);
            result.setSuccessCount(existingIds.size());
        }

        return Result.success(result);
    }

    /**
     * 获取用户统计
     *
     * @return 统计数据
     */

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        long total = imUserMapper.countImUsers();
        // 状态为 1 的用户表示启用/在线
        ImUser queryUser = new ImUser();
        queryUser.setStatus(1);
        long online = imUserMapper.selectImUserCount(queryUser);

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("online", online);
        stats.put("offline", total - online);

        return Result.success(stats);
    }

    /**
     * 批量导入用户
     *
     * @param request 批量导入请求
     * @return 导入结果
     */
    @PostMapping("/import")
    public Result<BatchOperationResult> batchImport(@Valid @RequestBody ImUserBatchImportRequest request) {
        BatchOperationResult result = imUserService.batchImportUsers(request);
        return Result.success(result);
    }
}

