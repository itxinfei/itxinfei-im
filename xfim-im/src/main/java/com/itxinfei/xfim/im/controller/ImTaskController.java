package com.itxinfei.xfim.im.controller;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itxinfei.xfim.im.common.Result;
import com.itxinfei.xfim.im.dto.task.ImTaskCreateRequest;
import com.itxinfei.xfim.im.dto.task.ImTaskQueryRequest;
import com.itxinfei.xfim.im.dto.task.ImTaskUpdateRequest;
import com.itxinfei.xfim.im.service.ImTaskService;
import com.itxinfei.xfim.im.util.SecurityUtils;
import com.itxinfei.xfim.im.vo.task.ImTaskDetailVO;
import com.itxinfei.xfim.im.vo.task.ImTaskVO;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 任务管理控制器
 * 提供任务创建、分配、跟踪、统计等功能
 *
 * @author itxinfei
 */

@RestController
@RequestMapping("/api/im/task")
public class ImTaskController {

    private final ImTaskService taskService;

    /**
     * 构造器注入依赖
     *
     * @param taskService 任务服务
     */
    public ImTaskController(ImTaskService taskService) {
        this.taskService = taskService;
    }

    /**
     * 创建任务
     * 创建新的任务，可分配给指定成员
     *
     * @param request 创建请求
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 创建结果，包含任务ID
     * @apiNote 支持创建子任务，通过parentId指定父任务
     */
    
    @PostMapping("/create")
    public Result<Long> createTask(@Valid @RequestBody ImTaskCreateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        Long taskId = taskService.createTask(request, userId);
        return Result.success("创建成功", taskId);
    }

    /**
     * 更新任务
     * 更新任务的基本信息和状态
     *
     * @param request 更新请求
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 更新结果
     * @apiNote 任务负责人和创建人可更新任务信息
     */
    
    @PutMapping
    public Result<Void> updateTask(@Valid @RequestBody ImTaskUpdateRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.updateTask(request, userId);
        return Result.success("更新成功");
    }

    /**
     * 删除任务
     * 删除指定任务
     *
     * @param taskId 任务ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 删除结果
     * @apiNote 删除任务时同时删除其子任务
     */
    
    @DeleteMapping("/{taskId}")
    public Result<Void> deleteTask(@PathVariable Long taskId) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.deleteTask(taskId, userId);
        return Result.success("删除成功");
    }

    /**
     * 获取任务详情
     * 查询指定任务的详细信息
     *
     * @param taskId 任务ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 任务详情
     * @apiDetail 包含任务基本信息、子任务、评论、附件等
     */
    
    @GetMapping("/{taskId}")
    public Result<ImTaskDetailVO> getTaskDetail(@PathVariable Long taskId) {
        Long userId = SecurityUtils.getLoginUserId();
        ImTaskDetailVO detail = taskService.getTaskDetail(taskId, userId);
        return Result.success(detail);
    }

    /**
     * 分页查询任务列表
     * 按条件分页查询任务列表
     *
     * @param request 查询条件
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 分页结果
     * @apiNote 支持按关键词、状态、优先级、负责人等条件筛选
     */
    
    @PostMapping("/page")
    public Result<IPage<ImTaskVO>> getTaskPage(@RequestBody ImTaskQueryRequest request) {
        Long userId = SecurityUtils.getLoginUserId();
        IPage<ImTaskVO> page = taskService.getTaskPage(request, userId);
        return Result.success(page);
    }

    /**
     * 获取我的任务列表
     * 查询分配给当前用户的任务列表
     *
     * @param status 任务状态（可选）
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 任务列表
     * @apiNote status可选值：PENDING待办、IN_PROGRESS进行中、COMPLETED已完成
     */
    
    @GetMapping("/my")
    public Result<List<ImTaskVO>> getMyTasks(@RequestParam(required = false) String status) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImTaskVO> list = taskService.getMyTasks(userId, status);
        return Result.success(list);
    }

    /**
     * 获取我创建的任务列表
     * 查询当前用户创建的任务列表
     *
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 任务列表
     */
    
    @GetMapping("/created")
    public Result<List<ImTaskVO>> getMyCreatedTasks() {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImTaskVO> list = taskService.getMyCreatedTasks(userId);
        return Result.success(list);
    }

    /**
     * 分配任务
     * 将任务分配给指定成员
     *
     * @param taskId 任务ID
     * @param assigneeId 负责人ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     * @apiNote 只有任务创建人可以分配任务
     */
    
    @PutMapping("/{taskId}/assign")
    public Result<Void> assignTask(@PathVariable Long taskId,
                                   @RequestParam Long assigneeId) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.assignTask(taskId, assigneeId, userId);
        return Result.success("分配成功");
    }

    /**
     * 更新任务状态
     * 更新任务的状态
     *
     * @param taskId 任务ID
     * @param status 状态（PENDING、IN_PROGRESS、COMPLETED、CANCELLED、BLOCKED）
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     */
    
    @PutMapping("/{taskId}/status")
    public Result<Void> updateStatus(@PathVariable Long taskId,
                                    @RequestParam String status) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.updateTaskStatus(taskId, status, userId);
        return Result.success("状态更新成功");
    }

    /**
     * 更新任务进度
     * 更新任务的完成进度
     *
     * @param taskId 任务ID
     * @param percent 完成百分比（0-100）
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     */
    
    @PutMapping("/{taskId}/progress")
    public Result<Void> updateProgress(@PathVariable Long taskId,
                                      @RequestParam Integer percent) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.updateProgress(taskId, percent, userId);
        return Result.success("进度更新成功");
    }

    /**
     * 关注/取消关注任务
     * 切换任务的关注状态
     *
     * @param taskId 任务ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     */
    
    @PutMapping("/{taskId}/follow")
    public Result<Void> toggleFollow(@PathVariable Long taskId) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.toggleFollow(taskId, userId);
        return Result.success("操作成功");
    }

    /**
     * 添加任务评论
     * 为指定任务添加评论
     *
     * @param taskId 任务ID
     * @param content 评论内容
     * @param replyToId 回复的评论ID（可选）
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 评论ID
     */
    
    @PostMapping("/{taskId}/comment")
    public Result<Long> addComment(@PathVariable Long taskId,
                                  @RequestParam String content,
                                  @RequestParam(required = false) Long replyToId) {
        Long userId = SecurityUtils.getLoginUserId();
        Long commentId = taskService.addComment(taskId, content, replyToId, userId);
        return Result.success("评论成功", commentId);
    }

    /**
     * 获取任务评论列表
     * 查询指定任务的评论列表
     *
     * @param taskId 任务ID
     * @return 评论列表
     */
    
    @GetMapping("/{taskId}/comments")
    public Result<List<Map<String, Object>>> getComments(@PathVariable Long taskId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<Map<String, Object>> comments = taskService.getComments(taskId, userId);
        return Result.success(comments);
    }

    /**
     * 获取任务统计信息
     * 获取当前用户的任务统计数据
     *
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 统计信息
     * @apiNote 包含待办、进行中、已完成、逾期等任务数量
     */
    
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        Long userId = SecurityUtils.getLoginUserId();
        Map<String, Object> stats = taskService.getTaskStatistics(userId);
        return Result.success(stats);
    }

    /**
     * 批量删除任务
     * 批量删除多个任务
     *
     * @param taskIds 任务ID列表
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     */
    
    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@RequestBody List<Long> taskIds) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.batchDelete(taskIds, userId);
        return Result.success("批量删除成功");
    }

    /**
     * 批量更新任务状态
     * 批量更新多个任务的状态
     *
     * @param taskIds 任务ID列表
     * @param status 目标状态
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 操作结果
     */
    
    @PutMapping("/batch/status")
    public Result<Void> batchUpdateStatus(@RequestBody List<Long> taskIds,
                                         @RequestParam String status) {
        Long userId = SecurityUtils.getLoginUserId();
        taskService.batchUpdateStatus(taskIds, status, userId);
        return Result.success("批量更新成功");
    }

    /**
     * 获取子任务列表
     * 查询指定任务的子任务列表
     *
     * @param parentId 父任务ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 子任务列表
     */
    
    @GetMapping("/subtasks/{parentId}")
    public Result<List<ImTaskVO>> getSubtasks(@PathVariable Long parentId) {
        Long userId = SecurityUtils.getLoginUserId();
        List<ImTaskVO> list = taskService.getSubtasks(parentId, userId);
        return Result.success(list);
    }

    /**
     * 复制任务
     * 复制指定任务创建副本
     *
     * @param taskId 任务ID
     * @param userId 当前登录用户ID，从请求头中获取
     * @return 新任务ID
     */
    
    @PostMapping("/{taskId}/copy")
    public Result<Long> copyTask(@PathVariable Long taskId) {
        Long userId = SecurityUtils.getLoginUserId();
        Long newTaskId = taskService.copyTask(taskId, userId);
        return Result.success("复制成功", newTaskId);
    }
}

