package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImMessageEditHistory;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImMessageEditHistoryMapper;
import com.itxinfei.xfim.im.service.ImMessageEditHistoryService;
import com.itxinfei.xfim.im.vo.message.MessageEditHistoryVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 消息编辑历史服务实现
 *
 * @author itxinfei
 */
@Service
public class ImMessageEditHistoryServiceImpl implements ImMessageEditHistoryService {

    private static final Logger log = LoggerFactory.getLogger(ImMessageEditHistoryServiceImpl.class);

    @Autowired
    private ImMessageEditHistoryMapper editHistoryMapper;

    @Autowired
    private com.itxinfei.xfim.im.util.MessageEncryptionUtil encryptionUtil;

    @Autowired
    private com.itxinfei.xfim.im.mapper.ImMessageMapper messageMapper;

    @Autowired
    private com.itxinfei.xfim.im.security.ImConversationAccessHelper accessHelper;

    /**
     * 校验当前用户能看到这条消息：消息存在、未删除、且用户属于该会话
     *
     * @return 消息对象；已撤回时返回 null（历史同样不再对外提供）
     */
    private com.itxinfei.xfim.im.domain.ImMessage requireVisibleMessage(Long messageId, Long userId) {
        if (messageId == null || userId == null) {
            throw new BusinessException("参数不完整");
        }
        com.itxinfei.xfim.im.domain.ImMessage message = messageMapper.selectImMessageById(messageId);
        if (message == null || (message.getIsDeleted() != null && message.getIsDeleted() == 1)) {
            throw new BusinessException("消息不存在");
        }
        // 只认自己参与的会话，避免凭自增 messageId 猜读他人内容
        if (!accessHelper.isMember(userId, message.getConversationId())) {
            throw new BusinessException("无权查看该消息");
        }
        if (message.getIsRevoked() != null && message.getIsRevoked() == 1) {
            return null;
        }
        return message;
    }

    /**
     * 保存编辑历史
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveEditHistory(ImMessageEditHistory history) {
        try {
            history.setEditTime(LocalDateTime.now());
            history.setCreateTime(LocalDateTime.now());
            editHistoryMapper.insert(history);
            log.info("保存消息编辑历史成功：messageId={}, editorId={}",
                    history.getMessageId(), history.getEditorId());
        } catch (Exception e) {
            log.error("保存消息编辑历史失败：messageId={}", history.getMessageId(), e);
            throw e;
        }
    }

    /**
     * 查询消息的编辑历史列表
     */
    @Override
    public List<MessageEditHistoryVO> getEditHistory(Long messageId, Long userId) {
        com.itxinfei.xfim.im.domain.ImMessage visible = requireVisibleMessage(messageId, userId);
        if (visible == null) {
            // 已撤回的消息，历史内容不再对外提供
            return new java.util.ArrayList<>();
        }
        try {
            List<ImMessageEditHistory> historyList = editHistoryMapper.selectByMessageId(messageId);
            return historyList.stream().map(history -> {
                MessageEditHistoryVO vo = new MessageEditHistoryVO();
                BeanUtils.copyProperties(history, vo);
                vo.setOldContent(encryptionUtil.decryptMessage(history.getOldContent()));
                vo.setNewContent(encryptionUtil.decryptMessage(history.getNewContent()));
                return vo;
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询消息编辑历史失败：messageId={}", messageId, e);
            return null;
        }
    }

    /**
     * 统计消息的编辑次数
     */
    @Override
    public Integer countEditTimes(Long messageId, Long userId) {
        requireVisibleMessage(messageId, userId);
        try {
            return editHistoryMapper.countByMessageId(messageId);
        } catch (Exception e) {
            log.error("统计编辑次数失败：messageId={}", messageId, e);
            return 0;
        }
    }
}
