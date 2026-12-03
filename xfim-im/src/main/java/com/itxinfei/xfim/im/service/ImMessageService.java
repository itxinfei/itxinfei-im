package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.dto.message.ImMessageSendRequest;
import com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO;
import com.itxinfei.xfim.im.vo.message.ImMessageVO;
import com.itxinfei.xfim.im.websocket.WsFrame;

import java.util.List;

/**
 * 消息服务接口
 *
 * @author itxinfei
 */
public interface ImMessageService {

    /**
     * 发送消息
     *
     * @param request 发送请求
     * @param userId  当前用户ID
     * @return 消息VO(包含完整的消息信息)
     */
    ImMessageVO sendMessage(ImMessageSendRequest request, Long userId);

    /**
     * 获取会话消息列表
     *
     * @param conversationId 会话ID
     * @param userId         当前用户ID
     * @param lastId         最后一条消息ID（分页用）
     * @param limit          每页条数
     * @return 消息列表
     */
    List<ImMessageVO> getMessages(Long conversationId, Long userId, Long lastId, Integer limit);

    /**
     * 撤回消息
     *
     * @param messageId 消息ID
     * @param userId    当前用户ID
     */
    void recallMessage(Long messageId, Long userId);

    /**
     * 删除消息
     *
     * @param messageId 消息ID
     * @param userId    当前用户ID
     */
    void deleteMessage(Long messageId, Long userId);

    /**
     * 批量删除消息
     *
     * @param messageIds 消息ID列表
     * @param userId    当前用户ID
     */
    void batchDeleteMessages(List<Long> messageIds, Long userId);

    /**
     * 编辑消息
     *
     * @param messageId  消息ID
     * @param newContent 新内容
     * @param userId     当前用户ID
     */
    void editMessage(Long messageId, String newContent, Long userId);

    /**
     * 转发消息
     *
     * @param messageId        消息ID
     * @param toConversationId 目标会话ID（为空表示转发到原会话）
     * @param toUserId         目标用户ID（为空表示转发给原发送者）
     * @param content          转发时附加内容
     * @param userId           当前用户ID
     * @return 新消息ID
     */
    Long forwardMessage(Long messageId, Long toConversationId, Long toUserId, String content, Long userId);

    /**
     * 批量/合并转发消息
     *
     * @param request 批量转发请求
     * @param userId  操作用户ID
     */
    void batchForward(com.itxinfei.xfim.im.dto.message.ImMessageBatchForwardRequest request, Long userId);

    /**
     * 引用/回复消息
     *
     * @param messageId 原消息ID
     * @param content   引用内容
     * @param userId    当前用户ID
     * @return 引用消息ID
     */
    Long replyMessage(Long messageId, String content, Long userId);

    /**
     * 标记消息已读
     *
     * @param conversationId 会话ID
     * @param userId         当前用户ID
     * @param messageIds     消息ID列表
     * @param broadcast      是否广播已读回执
     */
    void markAsRead(Long conversationId, Long userId, List<Long> messageIds, boolean broadcast);

    /**
     * 会话级已读：把该用户在这个会话里的未读整体清零，lastRead 推到最新消息，并按需广播已读回执。
     * <p>
     * 与 {@link #markAsRead} 的区别：这里不需要前端列出具体消息ID，适合"点开会话即已读"场景。
     *
     * @param conversationId 会话ID
     * @param userId         当前用户ID
     * @param broadcast      是否广播已读回执
     */
    void markConversationRead(Long conversationId, Long userId, boolean broadcast);

    /**
     * 搜索消息
     * 支持关键词搜索、时间范围筛选、消息类型筛选等
     *
     * @param conversationId 会话ID（可选，为空则搜索所有会话）
     * @param keyword        搜索关键词（可选）
     * @param messageType    消息类型（可选）
     * @param senderId       发送者ID（可选）
     * @param startTime      开始时间（可选）
     * @param endTime        结束时间（可选）
     * @param pageNum        页码
     * @param pageSize       每页数量
     * @param includeRevoked 是否包含撤回的消息
     * @param exactMatch     是否精确匹配
     * @param userId         当前用户ID
     * @return 搜索结果
     */
    ImMessageSearchResultVO searchMessages(Long conversationId, String keyword, String messageType,
            Long senderId, java.time.LocalDateTime startTime,
            java.time.LocalDateTime endTime, Integer pageNum, Integer pageSize,
            Boolean includeRevoked, Boolean exactMatch, Long userId);

    /**
     * 根据序列号范围获取增量消息 (用于 Seq 空隙填充)
     * @param conversationId 会话ID
     * @param startSeq 起始序列号 (exclusive)
     * @param endSeq 结束序列号 (inclusive)
     * @return 消息列表
     */
    List<ImMessageVO> getMessagesBySeqRange(Long conversationId, Long startSeq, Long endSeq);

    /**
     * 按 seq 游标增量同步会话消息（断线重连、多端同步、未读数校准）
     *
     * @param conversationId 会话ID
     * @param userId         当前登录用户（必须为会话成员）
     * @param sinceSeq       客户端已持有的最大 seq，传 0 或 null 表示从头拉
     * @param limit          单次最多返回条数（上限 500）
     * @return messages / nextSeq / hasMore
     */
    java.util.Map<String, Object> syncMessages(Long conversationId, Long userId, Long sinceSeq, Integer limit);

    /**
     * 获取用户今日发送的消息数量
     *
     * @param userId 用户ID
     * @return 今日消息数量
     */
    int getTodayMessageCount(Long userId);

    /**
     * 清空会话的所有消息（软删除，仅删除当前用户的消息）
     *
     * @param conversationId 会话ID
     * @param userId         当前用户ID
     */
    void clearConversationMessages(Long conversationId, Long userId);

    /**
     * 确认消息送达 (WebSocket ACK 处理)
     * 当对方收到消息后，调用此方法更新消息状态为 DELIVERED
     *
     * @param messageId 消息ID
     * @param userId   当前用户ID (接收方)
     */
    void confirmMessageDelivery(Long messageId, Long userId);

    /**
     * 标记消息为发送失败
     *
     * @param messageId 消息ID
     */
    void markMessageAsFailed(Long messageId);

    /**
     * 保存未送达消息（用于断线重连补发）
     *
     * @param userId 目标用户ID
     * @param frame  消息帧
     */
    void saveUndeliveredMessage(Long userId, WsFrame frame);

    /**
     * 删除已发送成功的未送达消息
     *
     * @param messageId 消息ID
     */
    void removeUndeliveredMessage(Long messageId);

    /**
     * 获取用户的未送达消息列表
     *
     * @param userId 用户ID
     * @return 未送达消息帧列表
     */
    List<WsFrame> getUndeliveredMessages(Long userId);

    /**
     * 管理员搜索消息（支持全量搜索）
     *
     * @param keyword 搜索关键词
     * @param messageType 消息类型
     * @param senderId 发送者ID
     * @param conversationId 会话ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 消息列表
     */
    List<com.itxinfei.xfim.im.domain.ImMessage> adminSearchMessages(String keyword, String messageType,
            Long senderId, Long conversationId,
            java.time.LocalDateTime startTime, java.time.LocalDateTime endTime,
            int offset, int limit);

    /**
     * 管理员统计搜索结果数量
     */
    int adminCountSearchResults(String keyword, String messageType,
            Long senderId, Long conversationId,
            java.time.LocalDateTime startTime, java.time.LocalDateTime endTime);

    /**
     * 管理员获取消息详情
     */
    com.itxinfei.xfim.im.domain.ImMessage adminGetMessageById(Long messageId);

    /**
     * 管理员删除消息
     */
    void adminDeleteMessage(Long messageId);

    /**
     * 管理员统计消息数量（按时间范围）
     */
    int adminCountMessagesByTimeRange(java.time.LocalDateTime startTime, java.time.LocalDateTime endTime,
            String messageType, boolean includeRevoked);
}
