package com.itxinfei.im.im.dto.message;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.dto.mention.ImMentionInfo;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 消息发送请求
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImMessageSendRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    @NotNull(message = "会话ID不能为空")
    private Long conversationId;

    /** 消息类型 */
    @NotBlank(message = "消息类型不能为空")
    private String type;

    /** 消息内容 */
    @NotBlank(message = "消息内容不能为空")
    private String content;

    /** 接收者ID（群组消息时必填） */
    private Long receiverId;

    /** 回复消息ID（用于回复/引用功能） */
    private Long replyToMessageId;

    /** 客户端消息ID（用于去重） */
    private String clientMsgId;

    /** 扩展数据（JSON格式，用于文件、图片等） */
    private String extra;

    /** 关联文件资产ID（文件/图片消息推荐传此字段，服务端据此回填文件名、大小与访问地址） */
    private Long fileId;

    /** 文件名（未传 fileId 时作为兜底） */
    private String fileName;

    /** 文件大小（未传 fileId 时作为兜底） */
    private Long fileSize;

    /** 文件地址（未传 fileId 时的兜底；可传对象键，服务端按存储配置换取访问地址） */
    private String fileUrl;

    /** @提及信息 */
    private ImMentionInfo mentionInfo;
}
