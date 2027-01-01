package com.itxinfei.im.im.service;

import com.itxinfei.im.im.domain.ImMessageEditHistory;
import com.itxinfei.im.im.vo.message.MessageEditHistoryVO;

import java.util.List;

/**
 * 消息编辑历史服务接口
 *
 * @author itxinfei（心飞为你飞）
 */
public interface ImMessageEditHistoryService {

    /**
     * 保存编辑历史
     *
     * @param history 编辑历史
     */
    void saveEditHistory(ImMessageEditHistory history);

    /**
     * 查询消息的编辑历史列表
     *
     * <p>调用方必须是该消息所在会话的成员；已撤回的消息不再对外提供历史。</p>
     *
     * @param messageId 消息 ID
     * @param userId    当前用户 ID
     * @return 编辑历史列表
     */
    List<MessageEditHistoryVO> getEditHistory(Long messageId, Long userId);

    /**
     * 统计消息的编辑次数（同样校验会话归属）
     *
     * @param messageId 消息 ID
     * @param userId    当前用户 ID
     * @return 编辑次数
     */
    Integer countEditTimes(Long messageId, Long userId);
}
