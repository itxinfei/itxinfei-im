package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.im.constant.MessageStatusConstants;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImConversation;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.domain.ImFileAsset;
import com.itxinfei.xfim.im.domain.ImMessageEditHistory;
import com.itxinfei.xfim.im.domain.ImUserSession;
import com.itxinfei.xfim.im.domain.ImGroup;
import com.itxinfei.xfim.im.domain.ImGroupMember;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.conversation.ImPrivateConversationCreateRequest;
import com.itxinfei.xfim.im.dto.mention.ImMentionInfo;
import com.itxinfei.xfim.im.dto.message.ImMessageSendRequest;
import com.itxinfei.xfim.im.dto.message.ImMessageBatchForwardRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImConversationMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImMessageEditHistoryMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImUserSessionMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMapper;
import com.itxinfei.xfim.im.mapper.ImGroupMemberMapper;
import com.itxinfei.xfim.im.service.ImConversationService;
import com.itxinfei.xfim.im.service.ImMessageMentionService;
import com.itxinfei.xfim.im.service.ImMessageService;
import com.itxinfei.xfim.im.service.ImSystemConfigService;
import com.itxinfei.xfim.im.util.AuditLogUtil;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.util.FileUrlResolver;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;
import com.itxinfei.xfim.im.listener.BotMessageListener;
import com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO;
import com.itxinfei.xfim.im.vo.message.ImMessageVO;
import com.itxinfei.xfim.im.websocket.WsFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(rollbackFor = Exception.class)
public class ImMessageServiceImpl implements ImMessageService {

    private static final Logger log = LoggerFactory.getLogger(ImMessageServiceImpl.class);

    private static final String CACHE_KEY_CONVERSATION_LIST = SystemConstants.CACHE_KEY_CONVERSATION_LIST;
    private static final String MESSAGE_TYPE_TEXT = MessageStatusConstants.MESSAGE_TYPE_TEXT;
    private static final String MESSAGE_TYPE_IMAGE = MessageStatusConstants.MESSAGE_TYPE_IMAGE;
    private static final String MESSAGE_TYPE_FILE = MessageStatusConstants.MESSAGE_TYPE_FILE;
    private static final String MESSAGE_TYPE_VIDEO = MessageStatusConstants.MESSAGE_TYPE_VIDEO;
    private static final String MESSAGE_TYPE_VOICE = MessageStatusConstants.MESSAGE_TYPE_VOICE;
    private static final String MESSAGE_TYPE_COMBINE_FORWARD = "COMBINE_FORWARD";
    private static final String CONVERSATION_TYPE_GROUP = MessageStatusConstants.CONVERSATION_TYPE_GROUP;
    private static final String URL_FETCH_STATUS_SUCCESS = "SUCCESS";
    private static final long LOCK_EXPIRE_SECONDS = 10L;
    private static final long LOCK_WAIT_TIMEOUT_MS = 3000L;
    private static final int ERROR_CODE_INTERNAL = 500;
    private static final int QUOTED_CONTENT_MAX_LENGTH = 50;

    private final ImMessageMapper imMessageMapper;
    private final com.itxinfei.xfim.im.mapper.ImMessageReactionMapper reactionMapper;
    private final com.itxinfei.xfim.im.mapper.ImMessageReadMapper readMapper;
    private final ImSysUserMapper imUserMapper;
    private final ImConversationMapper imConversationMapper;
    private final ImConversationMemberMapper imConversationMemberMapper;
    private final ImUserSessionMapper imUserSessionMapper;
    private final ImConversationService imConversationService;
    private final MessageEncryptionUtil encryptionUtil;
    private final ImMessageMentionService messageMentionService;
    private final ImMessageEditHistoryMapper editHistoryMapper;
    private final com.itxinfei.xfim.im.util.ImDistributedLock distributedLock;
    private final com.itxinfei.xfim.im.util.ImRedisUtil redisUtil;
    private final com.itxinfei.xfim.im.service.ImWebSocketBroadcastService broadcastService;
    private final ImSystemConfigService systemConfigService;
    private final com.itxinfei.xfim.im.service.ImUrlMetadataService urlMetadataService;
    private final com.itxinfei.xfim.im.service.ImMessageReadService messageReadService;
    private final com.itxinfei.xfim.im.service.ImMessageReactionService messageReactionService;
    private final com.itxinfei.xfim.im.service.ISensitiveWordService sensitiveWordService;
    private final ApplicationEventPublisher eventPublisher;
    private final com.itxinfei.xfim.im.search.ImMessageSearchService messageSearchService;
    private final com.itxinfei.xfim.im.search.ImMessageIndexService messageIndexService;
    private final com.itxinfei.xfim.im.mq.ImMessageEventPublisher messageEventPublisher;
    private final com.itxinfei.xfim.im.fanout.ImMessageFanout messageFanout;
    private final FileUrlResolver fileUrlResolver;
    private final ImGroupMapper imGroupMapper;
    private final ImGroupMemberMapper imGroupMemberMapper;
    private final com.itxinfei.xfim.im.security.ImConversationAccessHelper conversationAccessHelper;

    /**
     * 构造器注入依赖
     */
    public ImMessageServiceImpl(ImMessageMapper imMessageMapper,
                                 com.itxinfei.xfim.im.mapper.ImMessageReactionMapper reactionMapper,
                                 com.itxinfei.xfim.im.mapper.ImMessageReadMapper readMapper,
                                 ImSysUserMapper imUserMapper,
                                 ImConversationMapper imConversationMapper,
                                 ImConversationMemberMapper imConversationMemberMapper,
                                 ImUserSessionMapper imUserSessionMapper,
                                 ImConversationService imConversationService,
                                 MessageEncryptionUtil encryptionUtil,
                                 ImMessageMentionService messageMentionService,
                                 ImMessageEditHistoryMapper editHistoryMapper,
                                 com.itxinfei.xfim.im.util.ImDistributedLock distributedLock,
                                 com.itxinfei.xfim.im.util.ImRedisUtil redisUtil,
                                 com.itxinfei.xfim.im.service.ImWebSocketBroadcastService broadcastService,
                                 ImSystemConfigService systemConfigService,
                                 com.itxinfei.xfim.im.service.ImUrlMetadataService urlMetadataService,
                                 com.itxinfei.xfim.im.service.ImMessageReadService messageReadService,
                                 com.itxinfei.xfim.im.service.ImMessageReactionService messageReactionService,
                                 com.itxinfei.xfim.im.service.ISensitiveWordService sensitiveWordService,
                                 ApplicationEventPublisher eventPublisher,
                                 com.itxinfei.xfim.im.search.ImMessageSearchService messageSearchService,
                                 com.itxinfei.xfim.im.search.ImMessageIndexService messageIndexService,
                                 com.itxinfei.xfim.im.mq.ImMessageEventPublisher messageEventPublisher,
                                 com.itxinfei.xfim.im.fanout.ImMessageFanout messageFanout,
                                 FileUrlResolver fileUrlResolver,
                                 ImGroupMapper imGroupMapper,
                                 ImGroupMemberMapper imGroupMemberMapper,
                                 com.itxinfei.xfim.im.security.ImConversationAccessHelper conversationAccessHelper) {
        this.imMessageMapper = imMessageMapper;
        this.reactionMapper = reactionMapper;
        this.readMapper = readMapper;
        this.imUserMapper = imUserMapper;
        this.imConversationMapper = imConversationMapper;
        this.imConversationMemberMapper = imConversationMemberMapper;
        this.imUserSessionMapper = imUserSessionMapper;
        this.imConversationService = imConversationService;
        this.encryptionUtil = encryptionUtil;
        this.messageMentionService = messageMentionService;
        this.editHistoryMapper = editHistoryMapper;
        this.distributedLock = distributedLock;
        this.redisUtil = redisUtil;
        this.broadcastService = broadcastService;
        this.systemConfigService = systemConfigService;
        this.urlMetadataService = urlMetadataService;
        this.messageReadService = messageReadService;
        this.messageReactionService = messageReactionService;
        this.sensitiveWordService = sensitiveWordService;
        this.eventPublisher = eventPublisher;
        this.messageSearchService = messageSearchService;
        this.messageIndexService = messageIndexService;
        this.messageEventPublisher = messageEventPublisher;
        this.messageFanout = messageFanout;
        this.fileUrlResolver = fileUrlResolver;
        this.imGroupMapper = imGroupMapper;
        this.imGroupMemberMapper = imGroupMemberMapper;
        this.conversationAccessHelper = conversationAccessHelper;
    }

    /**
     * 从文本中提取第一个 URL
     */
    private String extractUrl(String content) {
        if (content == null || content.isEmpty()) {
            return null;
        }
        // 匹配 http/https 链接
        String regex = "(https?|ftp|file)://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(regex);
        java.util.regex.Matcher m = p.matcher(content);
        if (m.find()) {
            return m.group();
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImMessageVO sendMessage(ImMessageSendRequest request, Long userId) {
        // 幂等性检查：使用clientMsgId防止重复发送
        String clientMsgId = request.getClientMsgId();
        if (clientMsgId != null && !clientMsgId.isEmpty()) {
            Long existingMessageId = redisUtil.checkAndRecordClientMsgId(userId, clientMsgId);
            if (existingMessageId != null) {
                log.debug("消息已存在，跳过重复发送: clientMsgId={}, messageId={}", clientMsgId, existingMessageId);
                ImMessageVO existingVo = buildExistingMessageVo(existingMessageId, userId);
                if (existingVo != null) {
                    return existingVo;
                }
            }
        }

        SysUser sender = imUserMapper.selectImUserById(userId);
        if (sender == null) {
            BusinessExceptionHelper.throwUserNotFound();
        }

        Long conversationId = request.getConversationId();

        if (conversationId == null || conversationId == 0) {
            if (request.getReceiverId() == null || request.getReceiverId() == 0) {
                BusinessExceptionHelper.throwNotAllowed("会话ID和接收者ID不能同时为空");
            }

            ImPrivateConversationCreateRequest createRequest = new ImPrivateConversationCreateRequest();
            createRequest.setPeerUserId(request.getReceiverId());
            conversationId = imConversationService.createPrivateConversation(userId, createRequest);
        } else {
            ImConversation conversation = imConversationMapper.selectById(conversationId);
            if (conversation == null) {
                BusinessExceptionHelper.throwConversationNotFound();
            }
        }

        // 发送前置校验：必须是会话有效成员；群聊再校验全员禁言与个人禁言
        assertSendPermission(conversationId, userId);

        // 使用分布式锁防止并发发送消息导致的数据不一致
        final Long finalConversationId = conversationId;
        final String finalClientMsgId = clientMsgId;
        // 等待获取锁：同一会话并发发送时短暂排队，避免后发消息直接失败
        ImMessageVO messageVO = distributedLock.executeWithLockWait(
                com.itxinfei.xfim.im.util.ImDistributedLock.LockKeys.sendMessageKey(finalConversationId),
                LOCK_EXPIRE_SECONDS, // 10秒过期时间足够
                LOCK_WAIT_TIMEOUT_MS,
                () -> doSendMessage(request, userId, finalConversationId, sender, finalClientMsgId));

        return messageVO;
    }

    /**
     * 按已落库的消息构造返回 VO（幂等命中时复用，避免把别人的消息当成自己的重复消息）
     *
     * @param messageId 已存在的消息ID
     * @param userId    当前请求用户
     * @return 消息VO；消息不存在返回 null
     */
    private ImMessageVO buildExistingMessageVo(Long messageId, Long userId) {
        ImMessage existingMessage = imMessageMapper.selectImMessageById(messageId);
        if (existingMessage == null) {
            return null;
        }
        ImMessageVO vo = new ImMessageVO();
        BeanUtils.copyProperties(existingMessage, vo);
        vo.setContent(encryptionUtil.decryptMessage(existingMessage.getContent()));
        vo.setType(existingMessage.getMessageType());
        vo.setSendTime(existingMessage.getCreateTime());
        vo.setIsSelf(existingMessage.getSenderId().equals(userId));
        fileUrlResolver.enrich(existingMessage, vo);
        SysUser sender = imUserMapper.selectImUserById(existingMessage.getSenderId());
        if (sender != null) {
            vo.setSenderName(sender.getNickName());
            vo.setSenderAvatar(sender.getAvatar());
        }
        fillQuotedMessageSummary(vo, existingMessage);
        return vo;
    }

    /**
     * 会话读权限校验：必须是该会话的有效成员（过滤已退群/被踢的软删记录）
     *
     * @param conversationId 会话ID
     * @param userId         用户ID
     */
    private void requireActiveMember(Long conversationId, Long userId) {
        if (!conversationAccessHelper.isMember(userId, conversationId)) {
            BusinessExceptionHelper.throwNotAllowed("无权访问该会话的消息");
        }
    }

    /**
     * 发送权限校验：会话有效性 → 会话成员资格 → 群禁言。
     * <p>
     * 原先只校验会话存在，任何登录用户知道 conversationId 就能往任意会话发消息；
     * 全员禁言与个人禁言也只有管理接口，发送时不拦。
     *
     * @param conversationId 会话ID
     * @param userId         发送者
     */
    private void assertSendPermission(Long conversationId, Long userId) {
        ImConversation conversation = imConversationMapper.selectById(conversationId);
        if (conversation == null || (conversation.getIsDeleted() != null && conversation.getIsDeleted() == 1)) {
            BusinessExceptionHelper.throwConversationNotFound();
        }
        if (!conversationAccessHelper.isMember(userId, conversationId)) {
            BusinessExceptionHelper.throwNotAllowed("无权在该会话发送消息");
        }
        if (!MessageStatusConstants.CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conversation.getType())) {
            return;
        }
        List<ImGroup> groups = imGroupMapper.selectGroupsByConversationIds(
                java.util.Collections.singletonList(conversationId));
        if (groups == null || groups.isEmpty()) {
            log.warn("群会话 {} 未关联 im_group.conversation_id，跳过禁言校验", conversationId);
            return;
        }
        ImGroup group = groups.get(0);
        ImGroupMember member = imGroupMemberMapper.selectImGroupMemberByGroupIdAndUserId(group.getId(), userId);
        if (member == null) {
            // 群成员表查不到就视为已被移出/已退群，不能只因为还挂在会话成员表里就放行
            BusinessExceptionHelper.throwNotAllowed("你不是该群成员，无法发送群消息");
        }
        if ("OWNER".equals(member.getRole()) || "ADMIN".equals(member.getRole())) {
            return;
        }
        if (group.getAllMuted() != null && group.getAllMuted() == 1) {
            BusinessExceptionHelper.throwNotAllowed("群已开启全员禁言，仅群主或管理员可发言");
        }
        LocalDateTime muteEndTime = member.getMuteEndTime();
        if (muteEndTime != null && muteEndTime.isAfter(LocalDateTime.now())) {
            BusinessExceptionHelper.throwNotAllowed("你已被群管理员禁言至 " + muteEndTime);
        }
    }

    /**
     * 落库前标记加密状态与密钥版本。
     * is_encrypted / encryption_key_version 之前一直是默认值（0 / NULL），导致加密开了也没法区分密文与历史明文。
     */
    private void markEncryption(ImMessage message) {
        if (encryptionUtil.isEncryptionEnabled()) {
            message.setIsEncrypted(1);
            message.setEncryptionKeyVersion(encryptionUtil.getKeyVersion());
        } else {
            message.setIsEncrypted(0);
        }
    }

    /**
     * 实际执行发送消息的逻辑
     * 支持消息发送状态追踪
     */
    /**
     * 文件类消息落库：fileId 优先（校验资产存在、已 ACTIVE、归属于发送者），回填文件名与大小；
     * 未传 fileId 时兼容旧的 fileName/fileSize/fileUrl 字段。
     *
     * <p>file_url 列只存对象键或历史 URL，不存带时效的签名链接。</p>
     *
     * @param request 发送请求
     * @param message 待落库消息
     * @param userId  发送者
     */
    private void applyFileFields(ImMessageSendRequest request, ImMessage message, Long userId) {
        Long fileId = request.getFileId();
        if (fileId != null && fileId > 0) {
            ImFileAsset asset = fileUrlResolver.findAsset(fileId);
            if (asset == null) {
                throw new BusinessException("文件记录不存在，请先完成上传");
            }
            if (asset.getStatus() != null && !"ACTIVE".equalsIgnoreCase(asset.getStatus())) {
                throw new BusinessException("文件尚未上传完成");
            }
            if (asset.getUploaderId() != null && !asset.getUploaderId().equals(userId)) {
                throw new BusinessException("无权使用该文件");
            }
            message.setFileId(fileId);
            message.setFileName(asset.getFileName());
            message.setFileSize(asset.getFileSize());
            message.setFileUrl(asset.getFilePath());
            return;
        }
        message.setFileName(request.getFileName());
        message.setFileSize(request.getFileSize());
        message.setFileUrl(request.getFileUrl());
    }

    private ImMessageVO doSendMessage(ImMessageSendRequest request, Long userId, Long conversationId, SysUser sender,
            String clientMsgId) {
        // 锁内二次幂等校验：并发下两个相同 clientMsgId 的请求会在锁外同时 miss，必须进锁后再确认一次
        if (clientMsgId != null && !clientMsgId.isEmpty()) {
            Long existingId = redisUtil.checkAndRecordClientMsgId(userId, clientMsgId);
            if (existingId != null) {
                ImMessageVO existingVo = buildExistingMessageVo(existingId, userId);
                if (existingVo != null) {
                    log.debug("锁内命中幂等键，跳过重复发送: clientMsgId={}, messageId={}", clientMsgId, existingId);
                    return existingVo;
                }
            }
        }
        ImMessage message = new ImMessage();
        message.setConversationId(conversationId);
        message.setSenderId(userId);
        message.setReceiverId(request.getReceiverId());
        message.setMessageType(request.getType());
        message.setReplyToMessageId(request.getReplyToMessageId());

        // 文件类消息：以 fileId 为准回填文件名/大小，库里只存对象键，读取时现签访问地址
        applyFileFields(request, message, userId);

        String plainContent = request.getContent();

        // 敏感词过滤：仅对文本消息执行强制脱敏
        if (MESSAGE_TYPE_TEXT.equalsIgnoreCase(request.getType()) && plainContent != null) {
            plainContent = sensitiveWordService.filter(plainContent);
        }

        String contentToSave = encryptionUtil.encryptMessage(plainContent);
        message.setContent(contentToSave);
        markEncryption(message);
        message.setIsRevoked(0);
        message.setCreateTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());

        message.setClientMsgId(clientMsgId);
        message.setSendStatus(SystemConstants.MESSAGE_STATUS_SENDING);
        message.setSendRetryCount(0);
        // deliveredTime 不在这里设置，收到对方 ACK 后再更新

        // 生成递增 Seq (Doc-34 §2.1) — 使用 SQL 原子递增替代 Redis，避免事务回滚导致序号空洞
        // 临时 seq 先设为 0，commit 后通过同步回调从 Redis 获取真实值
        message.setSeq(0L);

        try {
            imMessageMapper.insertImMessage(message);
        } catch (Exception e) {
            log.error("插入消息失败: ", e);
            throw new BusinessException(ERROR_CODE_INTERNAL, "消息存储失败");
        }

        // 收集需要在事务提交后执行的 Redis 操作
        final Long msgId = message.getId();
        final Long convId = conversationId;
        final Long senderId = userId;
        final String finalClientMsgId = clientMsgId;
        // afterCommit 里分配真实 seq 后回填到这个引用，使发送响应与 WS ACK 都拿到正确 seq
        final java.util.concurrent.atomic.AtomicReference<ImMessageVO> voRef =
                new java.util.concurrent.atomic.AtomicReference<>();

        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
            new org.springframework.transaction.support.TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // 事务提交后再分配真实 seq，保证不会因回滚产生空洞
                    String seqKey = "im:seq:" + convId;
                    Long realSeq = redisUtil.increment(seqKey);
                    redisUtil.expire(seqKey, 30, java.util.concurrent.TimeUnit.DAYS);
                    // 回写 seq 到 DB（异步，失败不影响主流程）
                    try {
                        ImMessage seqUpdate = new ImMessage();
                        seqUpdate.setId(msgId);
                        seqUpdate.setSeq(realSeq);
                        imMessageMapper.updateImMessage(seqUpdate);
                    } catch (Exception e) {
                        log.warn("回写消息seq失败: msgId={}", msgId, e);
                    }

                    // 让内存对象与返回给客户端的 VO 同步拿到真实 seq（ES 索引也在其后执行，避免索引里 seq=0）
                    message.setSeq(realSeq);
                    if (voRef.get() != null) {
                        voRef.get().setSeq(realSeq);
                    }

                    // 记录幂等键
                    if (finalClientMsgId != null && !finalClientMsgId.isEmpty()) {
                        redisUtil.recordClientMsgId(userId, finalClientMsgId, msgId);
                    }

                    // 提交后写检索索引（ES 未启用时为空操作，失败不影响主流程）
                    try {
                        messageIndexService.index(message);
                    } catch (Exception e) {
                        log.warn("写入消息检索索引失败: msgId={}", msgId, e);
                    }

                    // 提交后投递消息事件到 RocketMQ（未启用时为空操作）
                    try {
                        messageEventPublisher.publish(message);
                    } catch (Exception e) {
                        log.warn("投递消息事件失败: msgId={}", msgId, e);
                    }

                    // 提交后多路分发（RabbitMQ 审计 / Kafka 指标 / Neo4j 关系 / InfluxDB / Qdrant）
                    try {
                        messageFanout.fanout(message);
                    } catch (Exception e) {
                        log.warn("消息多路分发失败: msgId={}", msgId, e);
                    }
                }
            }
        );

        try {
            ImConversation conversationUpdate = new ImConversation();
            conversationUpdate.setId(conversationId);
            conversationUpdate.setLastMessageId(message.getId());
            conversationUpdate.setLastMessageTime(message.getCreateTime());
            conversationUpdate.setUpdateTime(LocalDateTime.now());
            imConversationMapper.updateById(conversationUpdate);
        } catch (Exception e) {
            log.warn("更新会话最后一条消息失败: conversationId={}", conversationId);
        }

        List<com.itxinfei.xfim.im.domain.ImConversationMember> members = null;
        try {
            members = imConversationMemberMapper.selectByConversationId(conversationId);

            if (members != null && !members.isEmpty()) {
                // 批量获取所有非发送者的用户ID
                List<Long> memberUserIds = members.stream()
                        .filter(m -> m != null && m.getUserId() != null && !m.getUserId().equals(userId))
                        .map(com.itxinfei.xfim.im.domain.ImConversationMember::getUserId)
                        .collect(java.util.stream.Collectors.toList());

                // 批量更新未读数（单条SQL替代N条）
                if (!memberUserIds.isEmpty()) {
                    imConversationMemberMapper.batchIncrementUnreadCount(conversationId, memberUserIds, userId, 1);
                    // 批量更新Redis未读数
                    for (Long memberId : memberUserIds) {
                        incrementSessionUnread(conversationId, memberId, 1);
                    }
                }

                // 新消息到达，清除所有成员的会话列表缓存
                String cachePrefix = com.itxinfei.xfim.im.constant.SystemConstants.CACHE_KEY_CONVERSATION_LIST;
                for (com.itxinfei.xfim.im.domain.ImConversationMember member : members) {
                    if (member != null && member.getUserId() != null) {
                        redisUtil.delete(cachePrefix + member.getUserId());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("更新未读数失败: ", e);
        }

        try {
            ImMentionInfo mentionInfo = request.getMentionInfo();
            if (mentionInfo == null && request.getContent() != null) {
                mentionInfo = messageMentionService.parseMentions(request.getContent());
            }

            if (mentionInfo != null
                    && (mentionInfo.getUserIds() != null || Boolean.TRUE.equals(mentionInfo.getMentionAll()))) {
                mentionInfo.setConversationId(conversationId);
                messageMentionService.createMentions(message.getId(), mentionInfo, userId);
            }
        } catch (Exception e) {
            log.warn("处理@提及失败: ", e);
        }

        ImMessageVO vo = new ImMessageVO();
        BeanUtils.copyProperties(message, vo);
        vo.setContent(plainContent);
        vo.setType(message.getMessageType());
        vo.setIsSelf(true);
        vo.setSenderName(sender.getNickName());
        vo.setSenderAvatar(sender.getAvatar());
        vo.setSendTime(message.getCreateTime());
        vo.setStatus(1);
        fileUrlResolver.enrich(message, vo);
        voRef.set(vo);

        // 引用回复：发送返回的 VO 回填被引用消息摘要，前端无需依赖本地预填
        fillQuotedMessageSummary(vo, message);

        // 以下为可选增强逻辑，必须隔离异常
        try {
            if (MESSAGE_TYPE_TEXT.equalsIgnoreCase(request.getType()) && plainContent != null) {
                String url = extractUrl(plainContent);
                if (url != null) {
                    com.itxinfei.xfim.im.domain.ImUrlMetadata metadata = urlMetadataService.parseUrl(url);
                    if (metadata != null && URL_FETCH_STATUS_SUCCESS.equals(metadata.getFetchStatus())) {
                        ImMessageVO.UrlMetadataVO urlVO = new ImMessageVO.UrlMetadataVO();
                        BeanUtils.copyProperties(metadata, urlVO);
                        vo.setUrlMetadata(urlVO);
                    }
                }
            }
        } catch (Exception e) {
            log.debug("URL解析忽略: {}", e.getMessage());
        }

        try {
            ImConversation conversation = imConversationMapper.selectById(conversationId);
            if (conversation != null && CONVERSATION_TYPE_GROUP.equalsIgnoreCase(conversation.getType())) {
                Long groupId = conversation.getTargetId();
                if (groupId != null && MESSAGE_TYPE_TEXT.equalsIgnoreCase(message.getMessageType())) {
                    eventPublisher.publishEvent(
                            new BotMessageListener.GroupMessageEvent(conversationId, groupId, userId, plainContent)
                    );
                }
            }
        } catch (Exception e) {
            log.error("机器人事件发布失败（已忽略）");
        }

        // 异步解耦分发与 ACK 回执 (Doc-01 §3.2 & Doc-34 §2.2)
        List<Long> targetUserIds = new ArrayList<>();
        if (members != null) {
            for (com.itxinfei.xfim.im.domain.ImConversationMember member : members) {
                if (member.getUserId() != null) {
                    targetUserIds.add(member.getUserId());
                }
            }
        } else {
            targetUserIds.add(userId);
            if (request.getReceiverId() != null) {
                targetUserIds.add(request.getReceiverId());
            }
        }

        com.itxinfei.xfim.im.listener.MessageSendEvent sendEvent = new com.itxinfei.xfim.im.listener.MessageSendEvent(
            this, 
            vo, 
            targetUserIds, 
            clientMsgId
        );
        eventPublisher.publishEvent(sendEvent);

        return vo;
    }

    @Override
    public List<ImMessageVO> getMessages(Long conversationId, Long userId, Long lastId, Integer limit) {
        // 调试日志：记录接收到的 userId
        log.debug("getMessages 被调用 - conversationId={}, userId={}, lastId={}, limit={}",
                conversationId, userId, lastId, limit);

        // 权限校验：必须是该会话的有效成员（selectByConversationIdAndUserId 不过滤 is_deleted，已退群/被踢的仍能读到）
        requireActiveMember(conversationId, userId);

        List<ImMessageVO> voList = new ArrayList<>();

        // 参数校验和默认值（使用Optional优化）
        limit = Optional.ofNullable(limit)
                .filter(l -> l > 0)
                .map(l -> Math.min(l, SystemConstants.MAX_PAGE_SIZE))
                .orElse(SystemConstants.DEFAULT_PAGE_SIZE);

        // 构建查询条件
        ImMessage query = new ImMessage();
        query.setConversationId(conversationId);

        // 如果指定了lastId，只查询ID小于lastId的消息（用于向上翻页）
        if (lastId != null && lastId > 0) {
            query.setId(lastId);
            // 设置查询条件，需要在Mapper XML中实现 lt 条件
        }

        // 限制查询数量
        query.getParams().put("limit", limit);

        List<ImMessage> messageList = imMessageMapper.selectImMessageList(query);

        // 优化：批量查询发送者信息，避免N+1查询问题
        java.util.Set<Long> senderIds = new java.util.HashSet<>();
        java.util.Set<Long> replyToMessageIds = new java.util.HashSet<>();
        for (ImMessage message : messageList) {
            senderIds.add(message.getSenderId());
            if (message.getReplyToMessageId() != null && message.getReplyToMessageId() > 0) {
                replyToMessageIds.add(message.getReplyToMessageId());
            }
        }

        // 批量查询用户信息
        java.util.Map<Long, SysUser> userMap = new java.util.HashMap<>();
        if (!senderIds.isEmpty()) {
            List<SysUser> users = imUserMapper.selectImUserListByIds(new java.util.ArrayList<>(senderIds));
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        // 批量查询被回复的消息（用于获取其发送者信息）
        java.util.Set<Long> replyToSenderIds = new java.util.HashSet<>();
        java.util.Map<Long, ImMessage> replyToMessageMap = new java.util.HashMap<>();
        for (Long replyToId : replyToMessageIds) {
            ImMessage replyToMsg = imMessageMapper.selectImMessageById(replyToId);
            if (replyToMsg != null) {
                replyToMessageMap.put(replyToId, replyToMsg);
                if (replyToMsg.getSenderId() != null) {
                    replyToSenderIds.add(replyToMsg.getSenderId());
                }
            }
        }

        // 批量查询被回复消息的发送者信息
        if (!replyToSenderIds.isEmpty()) {
            List<SysUser> replyUsers = imUserMapper.selectImUserListByIds(new java.util.ArrayList<>(replyToSenderIds));
            for (SysUser user : replyUsers) {
                userMap.put(user.getUserId(), user);
            }
        }

        // --- 性能优化：批量预取增强数据 ---
        List<Long> msgIds = messageList.stream().map(ImMessage::getId).collect(java.util.stream.Collectors.toList());
        
        // 1. 批量预取 Reaction (按 message_id 分组)
        java.util.Map<Long, List<com.itxinfei.xfim.im.vo.reaction.ImMessageReactionVO>> reactionStatsMap = new java.util.HashMap<>();
        if (!msgIds.isEmpty()) {
            try {
                // 暂时利用 messageReactionService 循环获取作为降级，后续可真正实现 Mapper 批量统计
                // 鉴于目前已经注入了 Mapper，我直接在内存中聚合所有记录以达到最优性能
                List<com.itxinfei.xfim.im.domain.ImMessageReaction> allReactions = reactionMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.itxinfei.xfim.im.domain.ImMessageReaction>()
                                .in(com.itxinfei.xfim.im.domain.ImMessageReaction::getMessageId, msgIds)
                );
                // 内存中按 messageId 和 emoji 分组并转换 VO
                if (allReactions != null) {
                    java.util.Map<Long, java.util.Map<String, List<com.itxinfei.xfim.im.domain.ImMessageReaction>>> grouped = 
                        allReactions.stream().collect(java.util.stream.Collectors.groupingBy(
                            com.itxinfei.xfim.im.domain.ImMessageReaction::getMessageId,
                            java.util.stream.Collectors.groupingBy(com.itxinfei.xfim.im.domain.ImMessageReaction::getEmoji)
                        ));
                    
                    grouped.forEach((mid, emojiMap) -> {
                        List<com.itxinfei.xfim.im.vo.reaction.ImMessageReactionVO> subList = new ArrayList<>();
                        emojiMap.forEach((emoji, list) -> {
                            com.itxinfei.xfim.im.vo.reaction.ImMessageReactionVO rvo = new com.itxinfei.xfim.im.vo.reaction.ImMessageReactionVO();
                            rvo.setEmoji(emoji);
                            rvo.setCount(list.size());
                            rvo.setIsMine(list.stream().anyMatch(r -> r.getUserId().equals(userId)));
                            // 补充用户名列表（简化处理，仅取前3名）
                            subList.add(rvo);
                        });
                        reactionStatsMap.put(mid, subList);
                    });
                }
            } catch (Exception e) {
                log.warn("批量预取表情表态失败: {}", e.getMessage());
            }
        }

        // 2. 批量预取已读统计
        java.util.Map<Long, com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO> readStatusMap = new java.util.HashMap<>();
        if (!msgIds.isEmpty()) {
            try {
                List<java.util.Map<String, Object>> counts = readMapper.batchCountReadUsersByMessageIds(msgIds);
                if (counts != null) {
                    for (java.util.Map<String, Object> entry : counts) {
                        Long mid = ((Number) entry.get("message_id")).longValue();
                        Integer count = ((Number) entry.get("read_count")).intValue();
                        com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO rs = new com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO();
                        rs.setReadCount(count);
                        // totalCount 暂时由 Service 内部逻辑动态计算（取决于群成员数）
                        readStatusMap.put(mid, rs);
                    }
                }
            } catch (Exception e) {
                log.warn("批量预取已读状态失败: {}", e.getMessage());
            }
        }

        for (ImMessage message : messageList) {
            ImMessageVO vo = new ImMessageVO();
            BeanUtils.copyProperties(message, vo);

            // 明确设置 type 字段（ImMessage.messageType → ImMessageVO.type）
            vo.setType(message.getMessageType());
            // sendTime 为非库字段，需从 create_time 显式填充
            vo.setSendTime(message.getCreateTime());
            // 文件类消息补全 fileName/fileSize/fileUrl（签名地址）
            fileUrlResolver.enrich(message, vo);

            String decryptedContent = encryptionUtil.decryptMessage(message.getContent());
            vo.setContent(decryptedContent);
            vo.setEditedContent(encryptionUtil.decryptMessage(message.getEditedContent()));

            // 从Map中获取发送者信息（避免重复查询），使用Optional优化
            Optional.ofNullable(userMap.get(message.getSenderId()))
                    .ifPresent(sender -> {
                        vo.setSenderName(sender.getNickName());
                        vo.setSenderAvatar(sender.getAvatar());
                    });

            // 设置 isSelf 并记录调试日志
            boolean isSelf = message.getSenderId().equals(userId);
            vo.setIsSelf(isSelf);
            log.debug("消息 isSelf 判断 - messageId={}, senderId={}, userId={}, isSelf={}, senderName={}",
                    message.getId(), message.getSenderId(), userId, isSelf, vo.getSenderName());

            // 填充已读状态统计（仅发送者自己的消息展示已读/未读人数）
            if (isSelf) {
                com.itxinfei.xfim.im.vo.message.ImMessageReadStatusVO rsVO = readStatusMap.get(message.getId());
                if (rsVO != null) {
                    ImMessageVO.MessageReadStatus readStatus = new ImMessageVO.MessageReadStatus();
                    BeanUtils.copyProperties(rsVO, readStatus);
                    // 补充总人数（私聊2人，群聊暂不精确获取以保性能，前端可根据群成员列表显示）
                    vo.setReadStatus(readStatus);
                }
            }

            // 填充 URL 元数据预览 (保持现状，此方法内部带缓存且 JSoup 解析无法批量)
            if (MESSAGE_TYPE_TEXT.equalsIgnoreCase(message.getMessageType()) && decryptedContent != null) {
                String url = extractUrl(decryptedContent);
                if (url != null) {
                    try {
                        com.itxinfei.xfim.im.domain.ImUrlMetadata metadata = urlMetadataService.getByUrl(url);
                        if (metadata != null && URL_FETCH_STATUS_SUCCESS.equals(metadata.getFetchStatus())) {
                            ImMessageVO.UrlMetadataVO urlVO = new ImMessageVO.UrlMetadataVO();
                            BeanUtils.copyProperties(metadata, urlVO);
                            vo.setUrlMetadata(urlVO);
                        }
                    } catch (Exception e) {
                        log.warn("填充 URL 元数据失败: messageId={}, error={}", message.getId(), e.getMessage());
                    }
                }
            }

            // 填充表情表态统计（使用预取的 Map）
            vo.setReactions(reactionStatsMap.getOrDefault(message.getId(), new java.util.ArrayList<>()));

            // 处理引用消息（回复）
            if (message.getReplyToMessageId() != null && message.getReplyToMessageId() > 0) {
                vo.setReplyToMessageId(message.getReplyToMessageId());
                ImMessage quoted = replyToMessageMap.get(message.getReplyToMessageId());
                // 双保险：快照字段里若还留着原文，被引用消息已撤回/已删除时一并改成占位
                if (quoted != null && ((quoted.getIsRevoked() != null && quoted.getIsRevoked() == 1)
                        || (quoted.getIsDeleted() != null && quoted.getIsDeleted() == 1))) {
                    vo.setReplySnapshot((quoted.getIsRevoked() != null && quoted.getIsRevoked() == 1)
                            ? "[引用消息已撤回]" : "[引用消息已删除]");
                }
                ImMessageVO.QuotedMessageVO quotedMessage = buildQuotedMessageFromMap(
                        message.getReplyToMessageId(), replyToMessageMap, userMap);
                vo.setQuotedMessage(quotedMessage);
            }

            voList.add(vo);
        }

        // 重要：SQL返回的是按ID降序（最新的在前），需要反转以便前端按时间顺序显示
        java.util.Collections.reverse(voList);

        return voList;
    }

    /**
     * 构建引用消息VO（从预加载的Map中获取数据）
     * 优化版本，避免N+1查询问题
     *
     * @param messageId         被回复的消息ID
     * @param replyToMessageMap 预加载的消息Map
     * @param userMap           预加载的用户Map
     * @return 引用消息VO
     */
    /**
     * 为单条消息回填引用摘要（发送/幂等返回路径使用，列表路径走批量预加载）
     * <p>被引用消息已撤回或已删除时只给占位，不透出原文；异常不阻塞发送。</p>
     *
     * @param vo      待回填的消息VO
     * @param message 源消息实体
     */
    private void fillQuotedMessageSummary(ImMessageVO vo, ImMessage message) {
        if (vo == null || message == null || message.getReplyToMessageId() == null) {
            return;
        }
        try {
            ImMessage quoted = imMessageMapper.selectImMessageById(message.getReplyToMessageId());
            if (quoted == null) {
                return;
            }
            java.util.Map<Long, ImMessage> quotedMap = new java.util.HashMap<>();
            quotedMap.put(quoted.getId(), quoted);
            java.util.Map<Long, SysUser> quotedUserMap = new java.util.HashMap<>();
            SysUser quotedSender = imUserMapper.selectImUserById(quoted.getSenderId());
            if (quotedSender != null) {
                quotedUserMap.put(quoted.getSenderId(), quotedSender);
            }
            vo.setQuotedMessage(buildQuotedMessageFromMap(message.getReplyToMessageId(), quotedMap, quotedUserMap));
        } catch (Exception e) {
            log.warn("回填引用消息摘要失败（已忽略）: messageId={}, replyTo={}", message.getId(),
                    message.getReplyToMessageId(), e);
        }
    }

    private ImMessageVO.QuotedMessageVO buildQuotedMessageFromMap(
            Long messageId,
            java.util.Map<Long, ImMessage> replyToMessageMap,
            java.util.Map<Long, SysUser> userMap) {

        // 使用Optional优化：从Map中获取消息，若不存在则返回null
        return Optional.ofNullable(replyToMessageMap.get(messageId))
                .map(originalMessage -> {
                    ImMessageVO.QuotedMessageVO quotedMessage = new ImMessageVO.QuotedMessageVO();
                    quotedMessage.setId(originalMessage.getId());
                    quotedMessage.setType(originalMessage.getMessageType());
                    quotedMessage.setSendTime(originalMessage.getCreateTime());

                    // 从预加载的Map中获取发送者信息
                    String senderName = Optional.ofNullable(userMap.get(originalMessage.getSenderId()))
                            .map(SysUser::getNickName)
                            .orElse("未知用户");
                    quotedMessage.setSenderName(senderName);

                    // 被引用消息已撤回/已删除：只给占位，绝不透出原文
                    if (originalMessage.getIsRevoked() != null && originalMessage.getIsRevoked() == 1) {
                        quotedMessage.setContent("[引用消息已撤回]");
                        return quotedMessage;
                    }
                    if (originalMessage.getIsDeleted() != null && originalMessage.getIsDeleted() == 1) {
                        quotedMessage.setContent("[引用消息已删除]");
                        return quotedMessage;
                    }

                    // 解密并截取消息内容
                    String content = encryptionUtil.decryptMessage(originalMessage.getContent());

                    // 根据消息类型处理内容
                    String messageType = originalMessage.getMessageType();
                    if (MESSAGE_TYPE_IMAGE.equalsIgnoreCase(messageType) || MESSAGE_TYPE_FILE.equalsIgnoreCase(messageType)
                            || MESSAGE_TYPE_VIDEO.equalsIgnoreCase(messageType) || MESSAGE_TYPE_VOICE.equalsIgnoreCase(messageType)) {
                        quotedMessage.setIsFile(true);
                        // 文件类型消息显示文件名或类型标识
                        if (MESSAGE_TYPE_IMAGE.equalsIgnoreCase(messageType)) {
                            quotedMessage.setContent("[图片]");
                        } else if (MESSAGE_TYPE_VIDEO.equalsIgnoreCase(messageType)) {
                            quotedMessage.setContent("[视频]");
                        } else if (MESSAGE_TYPE_VOICE.equalsIgnoreCase(messageType)) {
                            quotedMessage.setContent("[语音]");
                        } else {
                            quotedMessage.setContent("[文件]");
                        }
                    } else {
                        // 文本消息截取前50个字符
                        quotedMessage.setIsFile(false);
                        if (content != null && content.length() > QUOTED_CONTENT_MAX_LENGTH) {
                            quotedMessage.setContent(content.substring(0, QUOTED_CONTENT_MAX_LENGTH) + "...");
                        } else {
                            quotedMessage.setContent(content);
                        }
                    }

                    return quotedMessage;
                })
                .orElse(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recallMessage(Long messageId, Long userId) {
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        if (!message.getSenderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权撤回该消息");
        }

        if (message.getIsRevoked() == 1) {
            BusinessExceptionHelper.throwNotAllowed("消息已撤回");
        }

        // 从系统配置获取撤回时间限制
        Integer timeLimit = systemConfigService.getMessageRecallTimeLimit();
        if (timeLimit == null) {
            timeLimit = 2; // 默认2分钟
        }
        LocalDateTime now = LocalDateTime.now();

        if (message.getCreateTime().plusMinutes(timeLimit).isBefore(now)) {
            BusinessExceptionHelper.throwNotAllowed("消息发送超过" + timeLimit + "分钟，无法撤回");
        }

        message.setIsRevoked(1);
        message.setRevokedTime(now);
        // 撤回即清空原文：库里只留占位文案，否则列表/增量/引用等读取链路
        // 仍会把密文解回原文，撤回等于没撤
        message.setContent(encryptionUtil.encryptMessage("[消息已撤回]"));
        message.setEditedContent("");
        imMessageMapper.updateImMessage(message);

        // 引用过这条消息的其它消息，快照里可能还留着原文，一并改成占位
        try {
            imMessageMapper.clearReplySnapshotByReplyToMessageId(messageId, "[引用消息已撤回]");
        } catch (Exception e) {
            log.warn("撤回后清理引用快照失败: msgId={}", messageId, e);
        }

        // 检索索引改为「撤回标记 + 占位文案」：不物理删文档，保留可追溯记录
        try {
            messageIndexService.index(message);
        } catch (Exception e) {
            log.warn("撤回后刷新检索索引失败: msgId={}", messageId, e);
        }

        // 记录审计日志
        AuditLogUtil.logRecallMessage(userId, messageId, true);

        // [分层对齐] 广播撤回通知给会话中的其他用户
        try {
            broadcastService.broadcastRecallNotification(message.getConversationId(), messageId, userId);
        } catch (Exception e) {
            log.error("广播撤回通知失败: conversationId={}, messageId={}", message.getConversationId(), messageId, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editMessage(Long messageId, String newContent, Long userId) {
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        if (!message.getSenderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权编辑该消息");
        }

        if (!MESSAGE_TYPE_TEXT.equals(message.getMessageType())) {
            BusinessExceptionHelper.throwNotAllowed("只能编辑文本消息");
        }

        if (message.getIsRevoked() == 1) {
            BusinessExceptionHelper.throwNotAllowed("已撤回的消息不能编辑");
        }

        LocalDateTime now = LocalDateTime.now();
        // 限制：消息发送超过指定时间不能编辑
        Integer editTimeLimit = systemConfigService.getMessageRecallTimeLimit();
        if (editTimeLimit == null) {
            editTimeLimit = SystemConstants.MESSAGE_EDIT_TIME_LIMIT; // 默认值
        }
        if (message.getCreateTime().plusMinutes(editTimeLimit).isBefore(now)) {
            BusinessExceptionHelper.throwNotAllowed("消息发送超过" + editTimeLimit + "分钟，无法编辑");
        }

        // 保存编辑历史（新内容与消息主体一致加密）
        String oldContent = message.getIsEdited() == 1 ? message.getEditedContent() : message.getContent();
        ImMessageEditHistory history = new ImMessageEditHistory();
        history.setMessageId(messageId);
        history.setOldContent(oldContent);
        history.setNewContent(encryptionUtil.encryptMessage(newContent));
        history.setEditorId(userId);
        history.setEditTime(now);
        history.setCreateTime(now);
        editHistoryMapper.insert(history);

        // 原子递增编辑次数
        imMessageMapper.incrementEditCount(messageId);

        // 更新消息内容：content 同步覆盖为新内容，保证列表/增量/检索都返回最新文案；
        // 旧内容已写入 im_message_edit_history.old_content，不丢历史
        String encryptedNewContent = encryptionUtil.encryptMessage(newContent);
        message.setContent(encryptedNewContent);
        message.setEditedContent(encryptedNewContent);
        message.setIsEdited(1);
        message.setEditTime(now);
        imMessageMapper.updateImMessage(message);

        // 编辑后刷新检索索引（索引内部会把密文解成明文写入）
        try {
            messageIndexService.index(message);
        } catch (Exception e) {
            log.warn("编辑后刷新检索索引失败: msgId={}", messageId, e);
        }

        // 广播通知：通知所有成员消息已编辑
        broadcastService.broadcastMessageUpdate(message.getConversationId(), messageId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long messageId, Long userId) {
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        // 软删除，设置is_deleted = 1
        // 注意：这里只允许删除自己的消息，或者管理员可以删除任何消息
        // 如果是双向删除（删除后对方也不可见），需要权限校验
        // 如果是单向删除（仅自己不可见），需要另外的表来记录删除状态
        // 这里简化实现，假设是双向删除，且只能删除自己的消息
        if (!message.getSenderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权删除该消息");
        }

        message.setIsDeleted(1);
        message.setDeletedTime(LocalDateTime.now());
        imMessageMapper.updateImMessage(message);

        // 软删除后同步移除检索索引，否则已删消息仍能搜出内容
        try {
            messageIndexService.delete(messageId);
        } catch (Exception e) {
            log.warn("删除消息后移除检索索引失败: msgId={}", messageId, e);
        }
        // 会话列表缓存里还带着这条消息的摘要，清掉所有成员的
        clearConversationListCache(message.getConversationId());
    }

    /**
     * 只清某个用户自己的会话列表缓存（未读/置顶这类"我的视角"状态变化用这个）
     */
    private void evictConversationListCache(Long userId) {
        if (userId == null) {
            return;
        }
        try {
            redisUtil.delete(CACHE_KEY_CONVERSATION_LIST + userId);
        } catch (Exception e) {
            log.warn("清除会话列表缓存失败: userId={}", userId, e);
        }
    }

    /**
     * 清除某会话所有成员的会话列表缓存（会话摘要可能已变化）
     */
    private void clearConversationListCache(Long conversationId) {
        if (conversationId == null) {
            return;
        }
        try {
            List<ImConversationMember> members = imConversationMemberMapper.selectByConversationId(conversationId);
            if (members == null) {
                return;
            }
            for (ImConversationMember member : members) {
                if (member != null && member.getUserId() != null) {
                    redisUtil.delete(CACHE_KEY_CONVERSATION_LIST + member.getUserId());
                }
            }
        } catch (Exception e) {
            log.warn("清理会话列表缓存失败: conversationId={}", conversationId, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteMessages(List<Long> messageIds, Long userId) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        for (Long messageId : messageIds) {
            try {
                deleteMessage(messageId, userId);
            } catch (Exception e) {
                log.warn("批量删除消息失败, messageId={}, error={}", messageId, e.getMessage());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearConversationMessages(Long conversationId, Long userId) {
        requireActiveMember(conversationId, userId);
        // 查询当前用户在指定会话中的所有消息ID
        List<Long> messageIds = imMessageMapper.selectMessageIdsByConversationIdAndSenderId(conversationId, userId);
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        // 批量软删除
        imMessageMapper.batchSoftDeleteMessages(messageIds);

        // 同步移除检索索引，避免清空后的消息仍能被搜到
        for (Long messageId : messageIds) {
            try {
                messageIndexService.delete(messageId);
            } catch (Exception e) {
                log.warn("清空会话时移除检索索引失败: msgId={}", messageId, e);
            }
        }
        clearConversationListCache(conversationId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long conversationId, Long userId, List<Long> messageIds, boolean broadcast) {
        requireActiveMember(conversationId, userId);
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }

        int readCount = 0;
        Long maxMessageId = null;

        List<ImMessage> messages = imMessageMapper.selectImMessageListByIds(messageIds);
        for (ImMessage message : messages) {
            if (message != null && !message.getSenderId().equals(userId)) {
                readCount++;
                if (maxMessageId == null || message.getId() > maxMessageId) {
                    maxMessageId = message.getId();
                }
            }
        }

        if (readCount > 0) {
            decrementSessionUnread(conversationId, userId, readCount);
            imConversationMemberMapper.decrementUnreadCount(conversationId, userId, readCount);
            // 会话列表有 Redis 缓存，不清掉的话标已读后刷新列表还是旧未读数
            evictConversationListCache(userId);
            if (maxMessageId != null) {
                updateSessionLastRead(conversationId, userId, maxMessageId);
                imConversationMemberMapper.updateLastReadMessageId(conversationId, userId, maxMessageId);

                // 根据broadcast参数决定是否广播已读回执
                if (broadcast) {
                    try {
                        broadcastService.broadcastReadReceipt(conversationId, maxMessageId, userId);
                    } catch (Exception e) {
                        log.error("广播已读同步失败: userId={}, conversationId={}", userId, conversationId, e);
                    }
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markConversationRead(Long conversationId, Long userId, boolean broadcast) {
        requireActiveMember(conversationId, userId);

        // 打开会话的语义是"整段读完"，直接把未读数清零，比按条数扣减更抗并发丢消息/重复上报
        ImUserSession userSession = ensureUserSession(conversationId, userId);
        int currentUnread = userSession.getUnreadCount() == null ? 0 : userSession.getUnreadCount();
        if (currentUnread > 0) {
            decrementSessionUnread(conversationId, userId, currentUnread);
        }
        imConversationMemberMapper.updateUnreadCount(conversationId, userId, 0);
        // 未读数已清零，会话列表缓存里的旧红点必须一起失效
        evictConversationListCache(userId);

        // lastRead 推到会话内最新一条，回执里的 messageId 才有意义
        ImMessage lastMessage = imMessageMapper.selectLastMessageByConversationId(conversationId);
        Long maxMessageId = lastMessage == null ? null : lastMessage.getId();
        if (maxMessageId == null) {
            return;
        }

        updateSessionLastRead(conversationId, userId, maxMessageId);
        imConversationMemberMapper.updateLastReadMessageId(conversationId, userId, maxMessageId);

        if (broadcast) {
            try {
                broadcastService.broadcastReadReceipt(conversationId, maxMessageId, userId);
            } catch (Exception e) {
                log.error("广播会话已读失败: userId={}, conversationId={}", userId, conversationId, e);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long forwardMessage(Long messageId, Long toConversationId, Long toUserId, String content, Long userId) {
        return forwardMessage(messageId, toConversationId, toUserId, content, userId, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long forwardMessage(Long messageId, Long toConversationId, Long toUserId, String content, Long userId, String clientMsgId) {
        ImMessage originalMessage = imMessageMapper.selectImMessageById(messageId);
        if (originalMessage == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        // 校验用户是否为目标会话有效成员，防止IDOR
        Long targetConvId = Optional.ofNullable(toConversationId).orElse(originalMessage.getConversationId());
        requireActiveMember(targetConvId, userId);

        // 解密原消息内容
        String decryptedContent = encryptionUtil.decryptMessage(originalMessage.getContent());

        ImMessage forwardMessage = new ImMessage();
        forwardMessage.setConversationId(targetConvId);
        forwardMessage.setSenderId(userId);
        forwardMessage.setReceiverId(
            Optional.ofNullable(toUserId).orElse(originalMessage.getReceiverId()));
        forwardMessage.setMessageType(originalMessage.getMessageType()); // 转发时保留原消息类型
        forwardMessage.setClientMsgId(clientMsgId); // 幂等性保护

        // 构建转发消息内容，包含原消息信息
        String forwardContent;
        if (content != null && !content.isEmpty()) {
            forwardContent = content + "\n\n[转发消息]" + decryptedContent;
        } else {
            forwardContent = "[转发消息]\n" + decryptedContent;
        }
        forwardMessage.setContent(encryptionUtil.encryptMessage(forwardContent));
        markEncryption(forwardMessage);

        forwardMessage.setForwardFromMessageId(messageId); // 设置转发来源消息ID
        // 附件消息转发时保留文件引用（fileId 为准，fileUrl 存对象键），否则转发后附件丢失
        forwardMessage.setFileId(originalMessage.getFileId());
        forwardMessage.setFileName(originalMessage.getFileName());
        forwardMessage.setFileSize(originalMessage.getFileSize());
        forwardMessage.setFileUrl(originalMessage.getFileUrl());
        forwardMessage.setIsRevoked(0);
        forwardMessage.setCreateTime(LocalDateTime.now());

        imMessageMapper.insertImMessage(forwardMessage);
        return forwardMessage.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchForward(com.itxinfei.xfim.im.dto.message.ImMessageBatchForwardRequest request, Long userId) {
        List<Long> messageIds = request.getMessageIds();
        List<Long> toConversationIds = request.getToConversationIds();
        List<String> failures = new ArrayList<>();

        if (Boolean.TRUE.equals(request.getIsCombine())) {
            // 合并转发：构造摘要内容
            StringBuilder combinedContent = new StringBuilder();
            String title = request.getTitle() != null ? request.getTitle() : "聊天记录";
            combinedContent.append("--- ").append(title).append(" ---\n");

            List<ImMessage> messages = imMessageMapper.selectImMessageListByIds(messageIds);
            messages.sort(java.util.Comparator.comparing(ImMessage::getId));

            for (ImMessage msg : messages) {
                SysUser sender = imUserMapper.selectImUserById(msg.getSenderId());
                String senderName = sender != null ? sender.getNickName() : "用户" + msg.getSenderId();
                String text = encryptionUtil.decryptMessage(msg.getContent());
                if (!MESSAGE_TYPE_TEXT.equalsIgnoreCase(msg.getMessageType())) {
                    text = "[" + msg.getMessageType() + "]";
                }
                combinedContent.append(senderName).append(": ").append(text).append("\n");
            }

            for (Long convId : toConversationIds) {
                try {
                    com.itxinfei.xfim.im.dto.message.ImMessageSendRequest sendReq = new com.itxinfei.xfim.im.dto.message.ImMessageSendRequest();
                    sendReq.setConversationId(convId);
                    sendReq.setType(MESSAGE_TYPE_COMBINE_FORWARD);
                    sendReq.setContent(combinedContent.toString());
                    this.sendMessage(sendReq, userId);
                } catch (Exception e) {
                    failures.add("会话" + convId + ": " + e.getMessage());
                    log.warn("批量转发部分失败: convId={}", convId, e);
                }
            }
        } else {
            // 逐条转发
            for (Long convId : toConversationIds) {
                for (Long msgId : messageIds) {
                    try {
                        this.forwardMessage(msgId, convId, null, null, userId);
                    } catch (Exception e) {
                        failures.add("消息" + msgId + "->会话" + convId + ": " + e.getMessage());
                        log.warn("批量转发部分失败: msgId={}, convId={}", msgId, convId, e);
                    }
                }
            }
        }

        if (!failures.isEmpty()) {
            log.warn("批量转发存在失败项: {}/{} 失败", failures.size(), toConversationIds.size() * messageIds.size());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long replyMessage(Long messageId, String content, Long userId) {
        return replyMessage(messageId, content, userId, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long replyMessage(Long messageId, String content, Long userId, String clientMsgId) {
        ImMessage originalMessage = imMessageMapper.selectImMessageById(messageId);
        if (originalMessage == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        if (content == null || content.trim().isEmpty()) {
            BusinessExceptionHelper.throwNotAllowed("回复内容不能为空");
        }

        // 回复也是一次发送：必须过会话成员与群禁言校验，否则可绕过 sendMessage 直接插消息
        assertSendPermission(originalMessage.getConversationId(), userId);

        ImMessage replyMessage = new ImMessage();
        replyMessage.setConversationId(originalMessage.getConversationId());
        replyMessage.setReceiverId(originalMessage.getSenderId());
        replyMessage.setSenderId(userId);
        replyMessage.setReplyToMessageId(messageId); // 设置回复消息ID
        replyMessage.setMessageType(MESSAGE_TYPE_TEXT); // 回复消息类型为TEXT
        replyMessage.setContent(encryptionUtil.encryptMessage(content));
        markEncryption(replyMessage);
        replyMessage.setClientMsgId(clientMsgId); // 幂等性保护
        replyMessage.setIsRevoked(0);
        replyMessage.setCreateTime(LocalDateTime.now());

        imMessageMapper.insertImMessage(replyMessage);
        return replyMessage.getId();
    }

    @Override
    public java.util.Map<String, Object> syncMessages(Long conversationId, Long userId, Long sinceSeq, Integer limit) {
        requireActiveMember(conversationId, userId);

        int size = Optional.ofNullable(limit)
                .filter(l -> l > 0)
                .map(l -> Math.min(l, 500))
                .orElse(200);
        Long cursor = (sinceSeq == null || sinceSeq < 0) ? 0L : sinceSeq;

        List<ImMessage> list = imMessageMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImMessage>()
                        .eq(ImMessage::getConversationId, conversationId)
                        .gt(ImMessage::getSeq, cursor)
                        .eq(ImMessage::getIsDeleted, 0)
                        .orderByAsc(ImMessage::getSeq)
                        .last("limit " + (size + 1)));

        boolean hasMore = list.size() > size;
        if (hasMore) {
            list = new ArrayList<>(list.subList(0, size));
        }

        List<ImMessageVO> voList = new ArrayList<>();
        for (ImMessage message : list) {
            ImMessageVO vo = new ImMessageVO();
            BeanUtils.copyProperties(message, vo);
            vo.setSendTime(message.getCreateTime());
            // sync 走的是 entity 直拷，isSelf 不会自动带上：不补这一行前端只能靠兜底猜归属，对方消息会显示成自己发的
            vo.setIsSelf(message.getSenderId() != null && message.getSenderId().equals(userId));
            vo.setContent(encryptionUtil.decryptMessage(message.getContent()));
            vo.setEditedContent(encryptionUtil.decryptMessage(message.getEditedContent()));
            fileUrlResolver.enrich(message, vo);
            voList.add(vo);
        }

        Long nextSeq = list.isEmpty() ? cursor : list.get(list.size() - 1).getSeq();
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("messages", voList);
        data.put("nextSeq", nextSeq);
        data.put("hasMore", hasMore);
        return data;
    }

    @Override
    public List<ImMessageVO> getMessagesBySeqRange(Long conversationId, Long startSeq, Long endSeq) {
        log.info("Gap filling: fetching messages for conversation {} from seq {} to {}", 
                 conversationId, startSeq, endSeq);
        
        List<ImMessage> messageList = imMessageMapper.selectList(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImMessage>()
                .eq(ImMessage::getConversationId, conversationId)
                .gt(ImMessage::getSeq, startSeq)
                .le(ImMessage::getSeq, endSeq)
                .eq(ImMessage::getIsDeleted, 0)
                .orderByAsc(ImMessage::getSeq)
        );

        List<ImMessageVO> voList = new ArrayList<>();
        // 简化版转换逻辑，仅针对同步包优化性能
        for (ImMessage message : messageList) {
            ImMessageVO vo = new ImMessageVO();
            BeanUtils.copyProperties(message, vo);
            vo.setSendTime(message.getCreateTime());
            vo.setContent(encryptionUtil.decryptMessage(message.getContent()));
            vo.setEditedContent(encryptionUtil.decryptMessage(message.getEditedContent()));
            fileUrlResolver.enrich(message, vo);
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public int getTodayMessageCount(Long userId) {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime todayEnd = todayStart.plusDays(1);

        return imMessageMapper.countBySenderIdAndTimeRange(userId, todayStart, todayEnd);
    }

    @Override
    public ImMessageSearchResultVO searchMessages(Long conversationId, String keyword, String messageType,
            Long senderId, LocalDateTime startTime, LocalDateTime endTime,
            Integer pageNum, Integer pageSize, Boolean includeRevoked,
            Boolean exactMatch, Long userId) {
        // 统一委托检索服务：ES 就绪走 ES（带高亮，支持中文全文），否则自动降级 MySQL LIKE
        return messageSearchService.search(conversationId, keyword, messageType, senderId,
                startTime, endTime, pageNum, pageSize, includeRevoked, exactMatch, userId);
    }

    /**
     * 生成高亮片段
     * 截取包含关键词的上下文
     *
     * @param content       原始内容
     * @param keyword       关键词
     * @param snippetLength 片段长度
     * @return 高亮片段
     */
    private String generateHighlightSnippet(String content, String keyword, int snippetLength) {
        if (content == null || content.isEmpty()) {
            return "";
        }

        String lowerContent = content.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int keywordIndex = lowerContent.indexOf(lowerKeyword);
        if (keywordIndex == -1) {
            if (content.length() > snippetLength) {
                return content.substring(0, snippetLength) + "...";
            }
            return content;
        }

        int start = Math.max(0, keywordIndex - snippetLength / 2);
        int end = Math.min(content.length(), start + snippetLength);

        if (end - start < snippetLength && start > 0) {
            start = Math.max(0, end - snippetLength);
        }

        String snippet = content.substring(start, end);

        if (start > 0) {
            snippet = "..." + snippet;
        }
        if (end < content.length()) {
            snippet = snippet + "...";
        }

        return snippet;
    }

    private void incrementSessionUnread(Long conversationId, Long userId, int delta) {
        ensureUserSession(conversationId, userId);
        int incrementValue = Math.max(delta, 0);
        imUserSessionMapper.incrementUnreadCount(userId, conversationId, incrementValue);
    }

    private void decrementSessionUnread(Long conversationId, Long userId, int delta) {
        ensureUserSession(conversationId, userId);
        int decrementValue = Math.max(delta, 0);
        imUserSessionMapper.decrementUnreadCount(userId, conversationId, decrementValue);
    }

    private void updateSessionLastRead(Long conversationId, Long userId, Long lastReadMessageId) {
        ensureUserSession(conversationId, userId);
        imUserSessionMapper.updateLastReadMessage(userId, conversationId, lastReadMessageId);
    }

    private ImUserSession ensureUserSession(Long conversationId, Long userId) {
        ImUserSession userSession = imUserSessionMapper.selectByUserIdAndConversationId(userId, conversationId);
        if (userSession != null) {
            return userSession;
        }

        // 唯一键 (user_id, conversation_id) 不区分软删除：先看有没有删掉的历史行，有就恢复，
        // 否则 insert 会撞唯一键，catch 里再查有效行又查不到，调用方拿到 null 直接 NPE
        ImUserSession deletedSession = imUserSessionMapper.selectAnyByUserIdAndConversationId(userId, conversationId);
        if (deletedSession != null) {
            return restoreUserSession(deletedSession);
        }

        try {
            ImUserSession newSession = new ImUserSession();
            newSession.setConversationId(conversationId);
            newSession.setUserId(userId);
            newSession.setIsPinned(0);
            newSession.setIsMuted(0);
            newSession.setIsArchived(0);
            newSession.setUnreadCount(0);
            newSession.setIsDeleted(0);
            newSession.setCreateTime(LocalDateTime.now());
            newSession.setUpdateTime(LocalDateTime.now());
            imUserSessionMapper.insert(newSession);
            return newSession;
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发插入冲突：另一线程刚建了行（或刚恢复了软删除行），以库里的有效行为准
            ImUserSession concurrent = imUserSessionMapper.selectAnyByUserIdAndConversationId(userId, conversationId);
            if (concurrent != null) {
                return restoreUserSession(concurrent);
            }
            throw new BusinessException(ERROR_CODE_INTERNAL, "同步会话状态失败");
        } catch (Exception e) {
            log.error("确保用户会话记录失败: userId={}, convId={}", userId, conversationId, e);
            throw new BusinessException(ERROR_CODE_INTERNAL, "同步会话状态失败");
        }
    }

    /** 恢复软删除的会话状态，未读数和已读位置取会话成员表，避免把历史未读冲成 0 */
    private ImUserSession restoreUserSession(ImUserSession session) {
        ImConversationMember member = imConversationMemberMapper
                .selectActiveByConversationIdAndUserId(session.getConversationId(), session.getUserId());
        Integer unread = member != null && member.getUnreadCount() != null ? member.getUnreadCount() : 0;
        Long lastRead = member != null ? member.getLastReadMessageId() : null;
        imUserSessionMapper.restoreDeleted(session.getUserId(), session.getConversationId(), unread, lastRead);
        ImUserSession restored = imUserSessionMapper
                .selectByUserIdAndConversationId(session.getUserId(), session.getConversationId());
        if (restored == null) {
            throw new BusinessException(ERROR_CODE_INTERNAL, "同步会话状态失败");
        }
        return restored;
    }

    @Override
    public void confirmMessageDelivery(Long messageId, Long userId) {
        if (messageId == null) {
            return;
        }
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            log.warn("确认消息送达失败: 消息不存在, messageId={}", messageId);
            return;
        }
        // 验证接收者是否为当前用户
        if (!userId.equals(message.getReceiverId())) {
            log.warn("确认消息送达失败: 接收者不匹配, messageId={}, expected={}, actual={}",
                    messageId, message.getReceiverId(), userId);
            return;
        }
        // 只有 SENDING 状态才能更新为 DELIVERED
        if (SystemConstants.MESSAGE_STATUS_SENDING.equals(message.getSendStatus())) {
            ImMessage update = new ImMessage();
            update.setId(messageId);
            update.setSendStatus(SystemConstants.MESSAGE_STATUS_DELIVERED);
            update.setDeliveredTime(LocalDateTime.now());
            imMessageMapper.updateImMessage(update);
            log.debug("消息已送达确认: messageId={}, receiverId={}", messageId, userId);
        }
    }

    @Override
    public void markMessageAsFailed(Long messageId) {
        if (messageId == null) {
            return;
        }
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            log.warn("标记消息失败失败: 消息不存在, messageId={}", messageId);
            return;
        }
        ImMessage update = new ImMessage();
        update.setId(messageId);
        update.setSendStatus(SystemConstants.MESSAGE_STATUS_FAILED);
        imMessageMapper.updateImMessage(update);
        log.info("消息标记为发送失败: messageId={}", messageId);
    }

    @Override
    public void saveUndeliveredMessage(Long userId, WsFrame frame) {
        if (userId == null || frame == null) {
            return;
        }
        try {
            redisUtil.cacheOfflineMessage(userId, frame);
            log.debug("保存未送达消息: userId={}, messageId={}", userId, frame.getRequestId());
        } catch (Exception e) {
            log.error("保存未送达消息失败: userId={}", userId, e);
        }
    }

    @Override
    public void removeUndeliveredMessage(Long messageId) {
        if (messageId == null) {
            return;
        }
        // 使用有序集合存储时，删除特定消息需要遍历
        // 这里简化实现，getOfflineMessages 会自动删除已获取的消息
        log.debug("移除已送达消息: messageId={}", messageId);
    }

    @Override
    public List<WsFrame> getUndeliveredMessages(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<WsFrame> frames = new ArrayList<>();
        try {
            frames = redisUtil.getOfflineMessages(userId, WsFrame.class);
            log.debug("获取未送达消息: userId={}, count={}", userId, frames.size());
        } catch (Exception e) {
            log.error("获取未送达消息失败: userId={}", userId, e);
        }
        return frames;
    }

    @Override
    public List<ImMessage> adminSearchMessages(String keyword, String messageType,
            Long senderId, Long conversationId,
            LocalDateTime startTime, LocalDateTime endTime,
            int offset, int limit) {
        return imMessageMapper.searchMessages(conversationId, keyword, messageType, senderId,
                startTime, endTime, false, false, offset, limit);
    }

    @Override
    public int adminCountSearchResults(String keyword, String messageType,
            Long senderId, Long conversationId,
            LocalDateTime startTime, LocalDateTime endTime) {
        return imMessageMapper.countSearchResults(conversationId, keyword, messageType, senderId,
                startTime, endTime, false, false);
    }

    @Override
    public ImMessage adminGetMessageById(Long messageId) {
        return imMessageMapper.selectImMessageById(messageId);
    }

    @Override
    public void adminDeleteMessage(Long messageId) {
        // 使用软删除，与用户端 deleteMessage 保持一致，避免级联引用（提及、反应、已读记录）断裂
        ImMessage message = imMessageMapper.selectImMessageById(messageId);
        if (message == null) {
            return;
        }
        message.setIsDeleted(1);
        message.setUpdateTime(LocalDateTime.now());
        imMessageMapper.updateImMessage(message);
    }

    @Override
    public int adminCountMessagesByTimeRange(LocalDateTime startTime, LocalDateTime endTime,
            String messageType, boolean includeRevoked) {
        return imMessageMapper.countSearchResults(null, null, messageType, null,
                startTime, endTime, includeRevoked, false);
    }
}
