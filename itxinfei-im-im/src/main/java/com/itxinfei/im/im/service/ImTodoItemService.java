package com.itxinfei.im.im.service;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.domain.ImTodoItem;

import java.util.List;

/**
 * 待办事项服务接口
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImTodoItemService {

    /**
     * 创建待办事项
     *
     * @param title 标题
     * @param description 描述
     * @param type 类型
     * @param relatedId 关联ID
     * @param userId 用户ID
     * @return 待办ID
     */
    Long createTodo(String title, String description, String type, Long relatedId, Long userId);

    /**
     * 创建待办事项（带优先级）
     *
     * @param title 标题
     * @param description 描述
     * @param priority 优先级：1=低, 2=中, 3=高
     * @param userId 用户ID
     * @return 待办ID
     */
    Long createTodoWithPriority(String title, String description, Integer priority, Long userId);

    /**
     * 获取用户待办列表
     *
     * @param userId 用户ID
     * @return 待办列表
     */
    List<ImTodoItem> getUserTodos(Long userId);

    /**
     * 获取用户未完成待办数量
     *
     * @param userId 用户ID
     * @return 数量
     */
    int getUncompletedCount(Long userId);

    /**
     * 标记待办为已完成
     *
     * @param todoId 待办ID
     * @param userId 用户ID
     */
    void markAsCompleted(Long todoId, Long userId);

    /**
     * 删除待办
     *
     * @param todoId 待办ID
     * @param userId 用户ID
     */
    void deleteTodo(Long todoId, Long userId);

    /**
     * 更新待办
     *
     * @param todoId 待办ID
     * @param title 标题
     * @param description 描述
     * @param userId 用户ID
     */
    void updateTodo(Long todoId, String title, String description, Long userId);

    /**
     * 获取用户指定类型的未完成待办数量
     *
     * @param userId 用户ID
     * @param type 待办类型
     * @return 数量
     */
    int getUncompletedCountByType(Long userId, String type);
}
