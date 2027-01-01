package com.itxinfei.im.im.search;

import com.itxinfei.im.im.vo.message.ImMessageSearchResultVO;

import java.time.LocalDateTime;

/**
 * 消息检索服务（ES 优先，MySQL 兜底）
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImMessageSearchService {

    /**
     * 检索消息
     *
     * @param conversationId 会话ID（可选）
     * @param keyword        关键词（可选，空则按条件分页）
     * @param messageType    消息类型（可选）
     * @param senderId       发送者ID（可选）
     * @param startTime      开始时间（可选）
     * @param endTime        结束时间（可选）
     * @param pageNum        页码
     * @param pageSize       每页条数
     * @param includeRevoked 是否包含撤回消息
     * @param exactMatch     是否精确匹配
     * @param userId         当前用户ID（用于 isSelf 标记）
     */
    ImMessageSearchResultVO search(Long conversationId, String keyword, String messageType, Long senderId,
                                   LocalDateTime startTime, LocalDateTime endTime, Integer pageNum, Integer pageSize,
                                   Boolean includeRevoked, Boolean exactMatch, Long userId);

    /**
     * 当前实际使用的检索引擎：es / mysql
     */
    String engine();
}
