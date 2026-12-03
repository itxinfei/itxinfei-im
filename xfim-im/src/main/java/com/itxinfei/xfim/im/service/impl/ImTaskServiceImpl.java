package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImTask;
import com.itxinfei.xfim.im.domain.ImTaskComment;
import com.itxinfei.xfim.im.domain.ImTaskAttachment;
import com.itxinfei.xfim.im.dto.task.ImTaskCreateRequest;
import com.itxinfei.xfim.im.dto.task.ImTaskQueryRequest;
import com.itxinfei.xfim.im.dto.task.ImTaskUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImTaskMapper;
import com.itxinfei.xfim.im.mapper.ImTaskCommentMapper;
import com.itxinfei.xfim.im.mapper.ImTaskAttachmentMapper;
import com.itxinfei.xfim.im.service.ImTaskService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.task.ImTaskDetailVO;
import com.itxinfei.xfim.im.vo.task.ImTaskVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 任务管理服务实现
 *
 * @author itxinfei
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImTaskServiceImpl implements ImTaskService {

    private static final Logger log = LoggerFactory.getLogger(ImTaskServiceImpl.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static String toJson(Object obj) {
        try { return MAPPER.writeValueAsString(obj); }
        catch (Exception e) { throw new RuntimeException("JSON序列化失败", e); }
    }

    private static final String STATUS_PENDING = "PENDING";
    private static final String TASK_NUMBER_PREFIX = "TASK-";
    private static final String TASK_COPY_SUFFIX = " (副本)";
    private static final int COMPLETION_PERCENT_COMPLETE = 100;
    /** 未删除状态 */
    private static final int NOT_DELETED = 0;
    /** 已删除状态 */
    private static final int DELETED = 1;

    @Autowired
    private ImTaskMapper taskMapper;

    @Autowired
    private ImTaskCommentMapper taskCommentMapper;

    @Autowired
    private ImTaskAttachmentMapper taskAttachmentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTask(ImTaskCreateRequest request, Long userId) {
        ImTask task = new ImTask();
        BeanUtils.copyProperties(request, task);

        // 生成任务编号
        task.setTaskNumber(generateTaskNumber());
        task.setCreatorId(userId);
        task.setStatus(STATUS_PENDING);
        task.setCompletionPercent(0);
        task.setHasSubtask(false);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());

        // 处理标签
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            task.setTags(String.join(",", request.getTags()));
        }

        // 处理关注人
        if (request.getFollowerIds() != null && !request.getFollowerIds().isEmpty()) {
            task.setFollowers(toJson(request.getFollowerIds()));
        }

        // 如果是子任务，先确认父任务对当前用户可见，避免给别人的任务挂子任务
        if (request.getParentId() != null) {
            ImTask parentTask = requireVisible(request.getParentId(), userId);
            parentTask.setHasSubtask(true);
            parentTask.setUpdateTime(LocalDateTime.now());
            taskMapper.updateById(parentTask);
        }

        taskMapper.insert(task);
        log.info("创建任务成功: taskId={}, title={}, creator={}", task.getId(), task.getTitle(), userId);
        return task.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTask(ImTaskUpdateRequest request, Long userId) {
        ImTask task = requireOperable(request.getId(), userId, "更新");

        // 更新字段
        if (request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getAssigneeId() != null) {
            task.setAssigneeId(request.getAssigneeId());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
            if (SystemConstants.STATUS_COMPLETED.equals(request.getStatus()) && task.getCompletedTime() == null) {
                task.setCompletedTime(LocalDateTime.now());
                task.setCompletionPercent(COMPLETION_PERCENT_COMPLETE);
            }
        }
        if (request.getStartDate() != null) {
            task.setStartDate(request.getStartDate());
        }
        if (request.getDueDate() != null) {
            task.setDueDate(request.getDueDate());
        }
        if (request.getEstimatedHours() != null) {
            task.setEstimatedHours(request.getEstimatedHours());
        }
        if (request.getActualHours() != null) {
            task.setActualHours(request.getActualHours());
        }
        if (request.getCompletionPercent() != null) {
            task.setCompletionPercent(request.getCompletionPercent());
            if (request.getCompletionPercent() == SystemConstants.TASK_COMPLETE_PERCENT && SystemConstants.STATUS_COMPLETED.equals(task.getStatus())) {
                task.setCompletedTime(LocalDateTime.now());
            }
        }
        if (request.getRemindTime() != null) {
            task.setRemindTime(request.getRemindTime());
        }
        if (request.getRemindType() != null) {
            task.setRemindType(request.getRemindType());
        }
        if (request.getRepeatType() != null) {
            task.setRepeatType(request.getRepeatType());
        }
        if (request.getRemark() != null) {
            task.setRemark(request.getRemark());
        }

        // 处理标签
        if (request.getTags() != null) {
            task.setTags(String.join(",", request.getTags()));
        }

        // 处理关注人
        if (request.getFollowerIds() != null) {
            task.setFollowers(toJson(request.getFollowerIds()));
        }

        task.setUpdateTime(LocalDateTime.now());
        taskMapper.updateById(task);
        log.info("更新任务成功: taskId={}, operator={}", request.getId(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTask(Long taskId, Long userId) {
        // 检查权限：创建人 / 负责人可删，避免 assigneeId 为空时 NPE
        ImTask task = requireOperable(taskId, userId, "删除");

        // 如果有子任务，子任务同步标记删除
        if (Boolean.TRUE.equals(task.getHasSubtask())) {
            List<ImTask> subtasks = taskMapper.selectSubtasks(taskId);
            for (ImTask subtask : subtasks) {
                subtask.setIsDeleted(DELETED);
                subtask.setUpdateTime(LocalDateTime.now());
                taskMapper.updateById(subtask);
            }
        }

        // 只做标记删除，不做物理删除
        task.setIsDeleted(DELETED);
        task.setUpdateTime(LocalDateTime.now());
        taskMapper.updateById(task);
        log.info("删除任务成功: taskId={}, operator={}", taskId, userId);
    }

    @Override
    public ImTaskDetailVO getTaskDetail(Long taskId, Long userId) {
        ImTask task = requireVisible(taskId, userId);

        ImTaskDetailVO detailVO = convertToDetailVO(task);

        // 获取子任务
        if (task.getHasSubtask()) {
            List<ImTask> subtasks = taskMapper.selectSubtasks(taskId);
            List<ImTaskVO> subtaskVOs = subtasks.stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());
            detailVO.setSubtasks(subtaskVOs);
        }

        // 获取评论
        List<Map<String, Object>> comments = getComments(taskId, userId);
        detailVO.setComments(convertToCommentVO(comments));

        // 获取附件
        List<ImTaskAttachment> attachments = taskAttachmentMapper.selectByTaskId(taskId);
        detailVO.setAttachments(convertToAttachmentVO(attachments));

        return detailVO;
    }

    @Override
    public IPage<ImTaskVO> getTaskPage(ImTaskQueryRequest request, Long userId) {
        // 由服务端注入当前用户，杜绝客户端传空条件翻全站任务
        request.setOwnerId(userId);
        Page<ImTask> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<ImTask> taskPage = taskMapper.selectTaskPage(page, request);

        Page<ImTaskVO> voPage = new Page<>(taskPage.getCurrent(), taskPage.getSize(), taskPage.getTotal());
        voPage.setRecords(batchConvertToVO(taskPage.getRecords()));

        return voPage;
    }

    @Override
    public List<ImTaskVO> getMyTasks(Long userId, String status) {
        List<ImTask> tasks = taskMapper.selectByAssigneeId(userId, status);
        return batchConvertToVO(tasks);
    }

    @Override
    public List<ImTaskVO> getMyCreatedTasks(Long userId) {
        List<ImTask> tasks = taskMapper.selectByCreatorId(userId);
        return batchConvertToVO(tasks);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignTask(Long taskId, Long assigneeId, Long userId) {
        ImTask task = requireCreator(taskId, userId, "分配");

        task.setAssigneeId(assigneeId);
        task.setUpdateTime(LocalDateTime.now());
        taskMapper.updateById(task);
        log.info("分配任务成功: taskId={}, assigneeId={}, operator={}", taskId, assigneeId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTaskStatus(Long taskId, String status, Long userId) {
        ImTask task = requireOperable(taskId, userId, "更新状态");

        task.setStatus(status);
        task.setUpdateTime(LocalDateTime.now());
        if (SystemConstants.STATUS_COMPLETED.equals(status)) {
            task.setCompletedTime(LocalDateTime.now());
            task.setCompletionPercent(COMPLETION_PERCENT_COMPLETE);
        }
        taskMapper.updateById(task);
        log.info("更新任务状态成功: taskId={}, status={}, operator={}", taskId, status, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProgress(Long taskId, Integer percent, Long userId) {
        ImTask task = requireOperable(taskId, userId, "更新进度");

        task.setCompletionPercent(percent);
        task.setUpdateTime(LocalDateTime.now());
        if (percent >= SystemConstants.TASK_COMPLETE_PERCENT) {
            task.setStatus(SystemConstants.STATUS_COMPLETED);
            task.setCompletedTime(LocalDateTime.now());
        }
        taskMapper.updateById(task);
        log.info("更新任务进度成功: taskId={}, percent={}, operator={}", taskId, percent, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleFollow(Long taskId, Long userId) {
        // 只允许创建人/负责人关注：否则任意登录用户都能靠"关注"给自己提权读取别人任务
        ImTask task = requireOperable(taskId, userId, "关注");

        Set<Long> followers = parseFollowerIds(task);

        if (followers.contains(userId)) {
            followers.remove(userId);
        } else {
            followers.add(userId);
        }

        task.setFollowers(toJson(followers));
        task.setUpdateTime(LocalDateTime.now());
        taskMapper.updateById(task);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addComment(Long taskId, String content, Long replyToId, Long userId) {
        requireVisible(taskId, userId);

        ImTaskComment comment = new ImTaskComment();
        comment.setTaskId(taskId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setReplyToUserId(replyToId);
        comment.setCreateTime(LocalDateTime.now());
        comment.setIsDeleted(NOT_DELETED);

        taskCommentMapper.insert(comment);
        log.info("添加任务评论成功: commentId={}, taskId={}, userId={}", comment.getId(), taskId, userId);
        return comment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long userId) {
        ImTaskComment comment = taskCommentMapper.selectById(commentId);
        if (comment == null) {
            BusinessExceptionHelper.throwCommentNotFound();
        }

        // 只有评论作者可以删除
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException("无权限删除此评论");
        }

        taskCommentMapper.softDelete(commentId, userId);
        log.info("删除任务评论成功: commentId={}, userId={}", commentId, userId);
    }

    @Override
    public List<Map<String, Object>> getComments(Long taskId, Long userId) {
        requireVisible(taskId, userId);

        List<ImTaskComment> comments = taskCommentMapper.selectByTaskId(taskId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ImTaskComment comment : comments) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("content", comment.getContent());
            map.put("commentatorId", comment.getUserId());
            map.put("commentatorName", comment.getUserNickname());
            map.put("commentatorAvatar", comment.getUserAvatar());
            map.put("replyToUserId", comment.getReplyToUserId());
            map.put("replyToUserNickname", comment.getReplyToUserNickname());
            map.put("commentTime", comment.getCreateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addAttachment(Long taskId, String fileName, String fileUrl, Long fileSize, Long userId) {
        requireVisible(taskId, userId);

        ImTaskAttachment attachment = new ImTaskAttachment();
        attachment.setTaskId(taskId);
        attachment.setFileName(fileName);
        attachment.setFileUrl(fileUrl);
        attachment.setFileSize(fileSize);
        attachment.setUploadUserId(userId);
        attachment.setUploadTime(LocalDateTime.now());

        taskAttachmentMapper.insert(attachment);
        log.info("添加任务附件成功: attachmentId={}, taskId={}, fileName={}", attachment.getId(), taskId, fileName);
        return attachment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAttachment(Long attachmentId, Long userId) {
        ImTaskAttachment attachment = taskAttachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            BusinessExceptionHelper.throwAttachmentNotFound();
        }

        // 只有上传者可以删除
        if (!attachment.getUploadUserId().equals(userId)) {
            throw new BusinessException("无权限删除此附件");
        }

        // 标记删除，不做物理删除
        attachment.setIsDeleted(DELETED);
        taskAttachmentMapper.updateById(attachment);
        log.info("删除任务附件成功: attachmentId={}, userId={}", attachmentId, userId);
    }

    @Override
    public Map<String, Object> getTaskStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 使用 COUNT 查询替代加载全表
        stats.put("pendingCount", taskMapper.countByAssigneeAndStatus(userId, STATUS_PENDING));
        stats.put("inProgressCount", taskMapper.countByAssigneeAndStatus(userId, SystemConstants.STATUS_IN_PROGRESS));
        stats.put("completedCount", taskMapper.countByAssigneeAndStatus(userId, SystemConstants.STATUS_COMPLETED));
        stats.put("uncompletedCount", taskMapper.countUncompletedByAssignee(userId));

        String currentDate = LocalDate.now().format(DATE_FORMATTER);
        stats.put("overdueCount", taskMapper.countOverdueByAssignee(userId, currentDate));
        stats.put("myCreatedCount", taskMapper.countByCreatorId(userId));

        return stats;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> taskIds, Long userId) {
        for (Long taskId : taskIds) {
            try {
                deleteTask(taskId, userId);
            } catch (Exception e) {
                log.warn("批量删除任务失败: taskId={}", taskId, e);
            }
        }
        log.info("批量删除任务成功: count={}, operator={}", taskIds.size(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(List<Long> taskIds, String status, Long userId) {
        for (Long taskId : taskIds) {
            try {
                updateTaskStatus(taskId, status, userId);
            } catch (Exception e) {
                log.warn("批量更新任务状态失败: taskId={}", taskId, e);
            }
        }
        log.info("批量更新任务状态成功: count={}, status={}, operator={}", taskIds.size(), status, userId);
    }

    @Override
    public List<ImTaskVO> getSubtasks(Long parentId, Long userId) {
        requireVisible(parentId, userId);
        List<ImTask> subtasks = taskMapper.selectSubtasks(parentId);
        return subtasks.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long copyTask(Long taskId, Long userId) {
        ImTask sourceTask = requireVisible(taskId, userId);

        ImTask newTask = new ImTask();
        BeanUtils.copyProperties(sourceTask, newTask);
        newTask.setId(null);
        newTask.setTaskNumber(generateTaskNumber());
        newTask.setTitle(sourceTask.getTitle() + TASK_COPY_SUFFIX);
        newTask.setCreatorId(userId);
        newTask.setStatus(STATUS_PENDING);
        newTask.setCompletionPercent(0);
        newTask.setCompletedTime(null);
        newTask.setCreateTime(LocalDateTime.now());
        newTask.setUpdateTime(LocalDateTime.now());

        taskMapper.insert(newTask);
        log.info("复制任务成功: sourceTaskId={}, newTaskId={}, operator={}", taskId, newTask.getId(), userId);
        return newTask.getId();
    }

    /**
     * 生成任务编号
     */
    private String generateTaskNumber() {
        return TASK_NUMBER_PREFIX + System.currentTimeMillis();
    }

    /**
     * 任务是否在当前用户的可见范围（创建人 / 负责人 / 关注人）
     */
    private boolean isVisibleTo(ImTask task, Long userId) {
        if (userId == null) {
            return false;
        }
        if (userId.equals(task.getCreatorId()) || userId.equals(task.getAssigneeId())) {
            return true;
        }
        return parseFollowerIds(task).contains(userId);
    }

    /**
     * 解析关注人ID列表
     */
    private Set<Long> parseFollowerIds(ImTask task) {
        if (task.getFollowers() == null || task.getFollowers().isEmpty()) {
            return new HashSet<>();
        }
        try {
            List<Long> list = MAPPER.readValue(task.getFollowers(),
                    MAPPER.getTypeFactory().constructCollectionType(List.class, Long.class));
            return new HashSet<>(list);
        } catch (Exception e) {
            log.warn("解析关注人失败: taskId={}", task.getId());
            return new HashSet<>();
        }
    }

    /**
     * 校验任务可见性，越权直接拒绝：
     * 避免任何人凭 taskId 读取别人任务的标题、描述、评论、附件
     */
    private ImTask requireVisible(Long taskId, Long userId) {
        ImTask task = taskMapper.selectById(taskId);
        if (task == null || (task.getIsDeleted() != null && task.getIsDeleted() == DELETED)) {
            BusinessExceptionHelper.throwTaskNotFound();
            return null;
        }
        if (!isVisibleTo(task, userId)) {
            throw new BusinessException("无权访问此任务");
        }
        return task;
    }

    /**
     * 校验任务写权限（创建人 / 负责人）
     */
    private ImTask requireOperable(Long taskId, Long userId, String action) {
        ImTask task = taskMapper.selectById(taskId);
        if (task == null || (task.getIsDeleted() != null && task.getIsDeleted() == DELETED)) {
            BusinessExceptionHelper.throwTaskNotFound();
            return null;
        }
        if (!userId.equals(task.getCreatorId()) && !userId.equals(task.getAssigneeId())) {
            throw new BusinessException("无权限" + action + "此任务");
        }
        return task;
    }

    /**
     * 校验任务创建人权限（分配负责人只允许创建人操作）
     */
    private ImTask requireCreator(Long taskId, Long userId, String action) {
        ImTask task = taskMapper.selectById(taskId);
        if (task == null || (task.getIsDeleted() != null && task.getIsDeleted() == DELETED)) {
            BusinessExceptionHelper.throwTaskNotFound();
            return null;
        }
        if (!userId.equals(task.getCreatorId())) {
            throw new BusinessException("无权限" + action + "此任务");
        }
        return task;
    }

    /**
     * 转换为VO
     */
    private ImTaskVO convertToVO(ImTask task) {
        return convertToVO(task, null, null, null);
    }

    /**
     * 转换为VO，支持预加载的子任务/评论数/附件数（避免N+1）
     */
    private ImTaskVO convertToVO(ImTask task, Map<Long, List<ImTask>> subtaskMap,
                                  Map<Long, Integer> commentCountMap, Map<Long, Integer> attachmentCountMap) {
        ImTaskVO vo = new ImTaskVO();
        BeanUtils.copyProperties(task, vo);

        vo.setPriorityDisplay(getPriorityDisplay(task.getPriority()));
        vo.setStatusDisplay(getStatusDisplay(task.getStatus()));
        vo.setTaskTypeDisplay(getTaskTypeDisplay(task.getTaskType()));

        if (task.getTags() != null && !task.getTags().isEmpty()) {
            vo.setTags(Arrays.asList(task.getTags().split(",")));
        }

        if (task.getDueDate() != null && !SystemConstants.STATUS_COMPLETED.equals(task.getStatus())) {
            boolean isOverdue = task.getDueDate().isBefore(LocalDate.now());
            vo.setIsOverdue(isOverdue);
            vo.setRemainingDays((int) (task.getDueDate().toEpochDay() - LocalDate.now().toEpochDay()));
        }

        // 子任务数量（优先使用预加载数据）
        if (task.getHasSubtask()) {
            List<ImTask> subtasks = subtaskMap != null ? subtaskMap.getOrDefault(task.getId(), Collections.emptyList()) : taskMapper.selectSubtasks(task.getId());
            vo.setSubtaskCount(subtasks.size());
            long completedCount = subtasks.stream().filter(t -> SystemConstants.STATUS_COMPLETED.equals(t.getStatus())).count();
            vo.setCompletedSubtaskCount((int) completedCount);
        }

        vo.setCommentCount(commentCountMap != null ? commentCountMap.getOrDefault(task.getId(), 0) : taskCommentMapper.countByTaskId(task.getId()));
        vo.setAttachmentCount(attachmentCountMap != null ? attachmentCountMap.getOrDefault(task.getId(), 0) : taskAttachmentMapper.countByTaskId(task.getId()));

        return vo;
    }

    /**
     * 批量转换任务列表，预加载子任务/评论数/附件数
     */
    private List<ImTaskVO> batchConvertToVO(List<ImTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量加载子任务
        Map<Long, List<ImTask>> subtaskMap = new HashMap<>();
        List<Long> parentIds = tasks.stream().filter(ImTask::getHasSubtask).map(ImTask::getId).collect(Collectors.toList());
        if (!parentIds.isEmpty()) {
            List<ImTask> allSubtasks = taskMapper.selectSubtasksByParentIds(parentIds);
            for (ImTask subtask : allSubtasks) {
                subtaskMap.computeIfAbsent(subtask.getParentId(), k -> new ArrayList<>()).add(subtask);
            }
        }

        // 批量加载评论数
        Map<Long, Integer> commentCountMap = new HashMap<>();
        List<Long> taskIds = tasks.stream().map(ImTask::getId).collect(Collectors.toList());
        for (Long taskId : taskIds) {
            commentCountMap.put(taskId, taskCommentMapper.countByTaskId(taskId));
        }

        // 批量加载附件数
        Map<Long, Integer> attachmentCountMap = new HashMap<>();
        for (Long taskId : taskIds) {
            attachmentCountMap.put(taskId, taskAttachmentMapper.countByTaskId(taskId));
        }

        return tasks.stream()
                .map(t -> convertToVO(t, subtaskMap, commentCountMap, attachmentCountMap))
                .collect(Collectors.toList());
    }

    /**
     * 转换为详情VO
     */
    private ImTaskDetailVO convertToDetailVO(ImTask task) {
        ImTaskDetailVO vo = new ImTaskDetailVO();
        BeanUtils.copyProperties(task, vo);

        // 设置显示名称
        vo.setPriorityDisplay(getPriorityDisplay(task.getPriority()));
        vo.setStatusDisplay(getStatusDisplay(task.getStatus()));
        vo.setTaskTypeDisplay(getTaskTypeDisplay(task.getTaskType()));
        vo.setRemindTypeDisplay(getRemindTypeDisplay(task.getRemindType()));

        // 解析标签
        if (task.getTags() != null && !task.getTags().isEmpty()) {
            vo.setTags(Arrays.asList(task.getTags().split(",")));
        }

        // 解析关注人
        if (task.getFollowers() != null && !task.getFollowers().isEmpty()) {
            try {
                List<Long> followerIds = MAPPER.readValue(task.getFollowers(),
                        MAPPER.getTypeFactory().constructCollectionType(List.class, Long.class));
                // 设置关注人详情
            } catch (Exception e) {
                log.warn("解析关注人失败: taskId={}", task.getId());
            }
        }

        // 计算是否逾期
        if (task.getDueDate() != null && !SystemConstants.STATUS_COMPLETED.equals(task.getStatus())) {
            boolean isOverdue = task.getDueDate().isBefore(LocalDate.now());
            vo.setIsOverdue(isOverdue);
            vo.setRemainingDays((int) (task.getDueDate().toEpochDay() - LocalDate.now().toEpochDay()));
        }

        // 设置子任务数量
        if (task.getHasSubtask()) {
            List<ImTask> subtasks = taskMapper.selectSubtasks(task.getId());
            long completedCount = subtasks.stream().filter(t -> SystemConstants.STATUS_COMPLETED.equals(t.getStatus())).count();
            vo.setSubtaskCount(subtasks.size());
            vo.setCompletedSubtaskCount((int) completedCount);
        }

        vo.setCommentCount(taskCommentMapper.countByTaskId(task.getId()));
        vo.setAttachmentCount(taskAttachmentMapper.countByTaskId(task.getId()));

        return vo;
    }

    /**
     * 转换为评论VO
     */
    private List<ImTaskDetailVO.TaskComment> convertToCommentVO(List<Map<String, Object>> comments) {
        return comments.stream().map(comment -> {
            ImTaskDetailVO.TaskComment commentVO = new ImTaskDetailVO.TaskComment();
            commentVO.setId(((Number) comment.get("id")).longValue());
            commentVO.setContent((String) comment.get("content"));
            commentVO.setCommentatorId(((Number) comment.get("commentatorId")).longValue());
            commentVO.setCommentatorName((String) comment.get("commentatorName"));
            commentVO.setCommentTime((LocalDateTime) comment.get("commentTime"));
            return commentVO;
        }).collect(Collectors.toList());
    }

    /**
     * 转换为附件VO
     */
    private List<ImTaskDetailVO.TaskAttachment> convertToAttachmentVO(List<ImTaskAttachment> attachments) {
        return attachments.stream().map(attachment -> {
            ImTaskDetailVO.TaskAttachment attachmentVO = new ImTaskDetailVO.TaskAttachment();
            attachmentVO.setId(attachment.getId());
            attachmentVO.setName(attachment.getFileName());
            attachmentVO.setUrl(attachment.getFileUrl());
            attachmentVO.setSize(attachment.getFileSize());
            attachmentVO.setFileType(attachment.getFileType());
            attachmentVO.setUploaderId(attachment.getUploadUserId());
            attachmentVO.setUploadTime(attachment.getUploadTime());
            attachmentVO.setUploaderName(attachment.getUploaderName());
            return attachmentVO;
        }).collect(Collectors.toList());
    }

    private String getPriorityDisplay(Integer priority) {
        if (priority == null) { return "中"; }
        switch (priority) {
            case 1: return "低";
            case 2: return "中";
            case 3: return "高";
            case 4: return "紧急";
            default: return "中";
        }
    }

    private String getStatusDisplay(String status) {
        if (status == null) { return "待办"; }
        switch (status) {
            case "PENDING": return "待办";
            case "IN_PROGRESS": return "进行中";
            case "COMPLETED": return "已完成";
            case "CANCELLED": return "已取消";
            case "BLOCKED": return "阻塞";
            default: return status;
        }
    }

    private String getTaskTypeDisplay(String taskType) {
        if (taskType == null) { return "个人"; }
        switch (taskType) {
            case "PERSONAL": return "个人";
            case "TEAM": return "团队";
            case "PROJECT": return "项目";
            default: return taskType;
        }
    }

    private String getRemindTypeDisplay(String remindType) {
        if (remindType == null) { return "无"; }
        switch (remindType) {
            case "NONE": return "无";
            case "EMAIL": return "邮件";
            case "SMS": return "短信";
            case "DING": return "钉钉";
            default: return remindType;
        }
    }
}
