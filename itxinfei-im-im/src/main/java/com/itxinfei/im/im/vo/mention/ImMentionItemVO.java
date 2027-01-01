package com.itxinfei.im.im.vo.mention;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @提及聚合项：把 im_message_mention 与它指向的消息、发送人、会话拼成一条可以直接渲染的列表项。
 * <p>
 * 前端「@我」标签页用这个渲染，不用再按 messageId 二次请求消息详情。
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImMentionItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 提及记录ID，标记已读时用 */
    private Long mentionId;

    /** 被提及的消息ID */
    private Long messageId;

    /** 消息所在会话ID */
    private Long conversationId;

    /** 会话名称（群名或单聊对方昵称） */
    private String conversationName;

    /** 会话类型：PRIVATE / GROUP */
    private String conversationType;

    /** 提及人（发消息的人） */
    private Long senderId;

    private String senderName;

    /** 消息类型：TEXT / IMAGE / FILE … */
    private String messageType;

    /** 消息正文摘要（服务端已解密并截断；已撤回时为占位文案） */
    private String content;

    /** 消息是否已撤回 */
    private Integer isRevoked;

    private LocalDateTime createTime;
}
