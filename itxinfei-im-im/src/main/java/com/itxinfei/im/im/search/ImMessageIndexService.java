package com.itxinfei.im.im.search;

import com.itxinfei.im.im.domain.ImMessage;

/**
 * 消息检索索引服务
 *
 * <p>搜索引擎为 MySQL 时全部方法退化为空操作（{@link #available()} 返回 false），
 * 调用方无需判断，直接调用即可。</p>
 *
 * @author itxinfei（心飞为你飞）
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
     * 标记删除单条消息索引（不物理删文档：保留可追溯记录，content 置空，
     * 搜索时按 deleted=false 过滤；仅当源数据已被物理清理时才移除文档）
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
