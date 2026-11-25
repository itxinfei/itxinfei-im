package com.itxinfei.im.search;

import com.itxinfei.im.domain.ImMessage;

/**
 * 消息检索索引服务
 *
 * <p>搜索引擎为 MySQL 时全部方法退化为空操作（{@link #available()} 返回 false），
 * 调用方无需判断，直接调用即可。</p>
 *
 * @author itxinfei
 */
public interface ImMessageIndexService {

    /**
     * 索引是否可用（ES 已连接且索引已就绪）
     */
    boolean available();

    /**
     * 写入/更新单条消息索引（内部解密内容，失败只告警）
     */
    void index(ImMessage message);

    /**
     * 删除单条消息索引
     */
    void delete(Long messageId);

    /**
     * 全量重建索引，返回写入条数
     */
    long rebuildAll();

    /**
     * 当前索引中的文档数（不可用时返回 -1）
     */
    long indexedCount();
}
