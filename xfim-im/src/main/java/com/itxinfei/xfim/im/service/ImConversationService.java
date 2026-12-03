package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.dto.conversation.ImConversationCreateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImConversationUpdateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImGroupConversationCreateRequest;
import com.itxinfei.xfim.im.dto.conversation.ImPrivateConversationCreateRequest;
import com.itxinfei.xfim.im.vo.conversation.ImConversationVO;

import java.util.List;

/**
 * 会话服务接口
 *
 * @author itxinfei
 */
public interface ImConversationService {

    /**
     * 获取用户会话列表
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ImConversationVO> getUserConversations(Long userId);

    /**
     * 获取用户会话列表（支持筛选）
     *
     * @param userId 用户ID
     * @param filter 筛选类型：all-全部，unread-未读，pinned-置顶，muted-免打扰，group-群聊，file-文件链接
     * @return 会话列表
     */
    List<ImConversationVO> getUserConversations(Long userId, String filter);

    /**
     * 更新会话草稿内容
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param draftContent 草稿内容（为null表示清除草稿）
     */
    void updateDraft(Long userId, Long conversationId, String draftContent);

    /**
     * 置顶消息（PIN）
     *
     * @param conversationId 会话ID
     * @param messageId 消息ID
     * @param userId 操作用户ID
     */
    void pinMessage(Long conversationId, Long messageId, Long userId);

    /**
     * 取消置顶消息
     *
     * @param conversationId 会话ID
     * @param userId 操作用户ID
     */
    void unpinMessage(Long conversationId, Long userId);

    /**
     * 获取会话详情
     *
     * @param conversationId 会话ID
     * @param userId 用户ID
     * @return 会话VO
     */
    ImConversationVO getConversationById(Long conversationId, Long userId);

    /**
     * 创建私聊会话
     *
     * @param userId 用户ID
     * @param request 创建请求
     * @return 会话ID
     */
    Long createPrivateConversation(Long userId, ImPrivateConversationCreateRequest request);

    /**
     * 创建群聊会话
     *
     * @param userId 用户ID
     * @param request 创建请求
     * @return 会话ID
     */
    Long createGroupConversation(Long userId, ImGroupConversationCreateRequest request);

    /**
     * 删除会话
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    void deleteConversation(Long userId, Long conversationId);

    /**
     * 设置会话置顶状态
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param isPinned 是否置顶
     */
    void pinConversation(Long userId, Long conversationId, Boolean isPinned);

    /**
     * 设置会话免打扰状态
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     * @param isMuted 是否免打扰
     */
    void muteConversation(Long userId, Long conversationId, Boolean isMuted);

    /**
     * 标记会话为已读
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    void markAsRead(Long userId, Long conversationId);

    /**
     * 手动标为未读（至少 1 条），用于把处理完的会话重新放回待办；
     * 不改变 lastReadMessageId，打开会话后仍走正常已读链路。
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    void markAsUnread(Long userId, Long conversationId);

    /**
     * 清除未读消息数
     *
     * @param userId 用户ID
     * @param conversationId 会话ID
     */
    void clearUnreadCount(Long userId, Long conversationId);

    /**
     * 获取未读消息总数
     *
     * @param userId 用户ID
     * @return 未读消息总数
     */
    Integer getTotalUnreadCount(Long userId);
    
    /**
     * 创建会话
     *
     * @param request 创建请求
     * @param userId 用户ID
     * @return 会话ID
     */
    Long createConversation(ImConversationCreateRequest request, Long userId);

    /**
     * 更新会话
     *
     * @param id 会话ID
     * @param request 更新请求
     * @param userId 用户ID
     */
    void updateConversation(Long id, ImConversationUpdateRequest request, Long userId);

    /**
     * 设置会话置顶状态
     *
     * @param id 会话ID
     * @param pinned 是否置顶
     * @param userId 用户ID
     */
    void setPinned(Long id, Boolean pinned, Long userId);

    /**
     * 设置会话免打扰状态
     *
     * @param id 会话ID
     * @param muted 是否免打扰
     * @param userId 用户ID
     */
    void setMuted(Long id, Boolean muted, Long userId);

    /**
     * 搜索会话
     *
     * @param keyword 关键词
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ImConversationVO> searchConversations(String keyword, Long userId);

    /**
     * 获取用户会话数量
     *
     * @param userId 用户ID
     * @return 会话数量
     */
    int getUserConversationCount(Long userId);
}