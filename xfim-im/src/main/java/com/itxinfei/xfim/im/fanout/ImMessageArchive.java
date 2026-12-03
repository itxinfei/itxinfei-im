package com.itxinfei.xfim.im.fanout;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 历史消息归档文档（MongoDB im_message_archive）
 *
 * @author itxinfei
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
