package com.itxinfei.im.im.fanout;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 历史消息归档文档（MongoDB im_message_archive）
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImMessageArchive {

    private Long id;

    private Long conversationId;

    private Long senderId;

    private String messageType;

    private String content;

    private String fileName;

    private LocalDateTime createTime;

    private LocalDateTime archivedAt;
}
