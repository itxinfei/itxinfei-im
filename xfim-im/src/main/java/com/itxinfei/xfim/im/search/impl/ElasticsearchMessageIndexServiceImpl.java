package com.itxinfei.xfim.im.search.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.CountResponse;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfim.im.config.ImSearchProperties;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.search.ImMessageIndexService;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elasticsearch 消息索引实现
 *
 * <p>索引中存放的是检索用的明文 content（库内仍是密文），仅内网 ES 可见；
 * engine 不是 es 时本 Bean 依然存在，但 {@link #available()} 恒为 false，调用方直接跳过。</p>
 *
 * @author itxinfei
 */
@Service
public class ElasticsearchMessageIndexServiceImpl implements ImMessageIndexService {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchMessageIndexServiceImpl.class);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 索引定义：content 用内置 cjk 分析器（按二元切分中文，官方镜像无需装插件即可检索中文）
     */
    private static final String INDEX_MAPPING = """
            {
              "settings": {
                "number_of_shards": 1,
                "number_of_replicas": 0,
                "analysis": { "analyzer": { "im_cjk": { "type": "cjk" } } }
              },
              "mappings": {
                "properties": {
                  "messageId":      { "type": "long" },
                  "conversationId": { "type": "long" },
                  "senderId":       { "type": "long" },
                  "messageType":    { "type": "keyword" },
                  "content":        { "type": "text", "analyzer": "im_cjk", "search_analyzer": "im_cjk",
                                      "fields": { "exact": { "type": "keyword", "ignore_above": 512 } } },
                  "fileName":       { "type": "text", "analyzer": "im_cjk" },
                  "createTime":     { "type": "date", "format": "yyyy-MM-dd HH:mm:ss" },
                  "revoked":        { "type": "boolean" },
                  "deleted":        { "type": "boolean" }
                }
              }
            }
            """;

    private final ObjectProvider<ElasticsearchClient> clientProvider;
    private final ImSearchProperties properties;
    private final ImMessageMapper messageMapper;
    private final MessageEncryptionUtil encryptionUtil;

    private volatile boolean ready;

    public ElasticsearchMessageIndexServiceImpl(ObjectProvider<ElasticsearchClient> clientProvider,
                                                ImSearchProperties properties,
                                                ImMessageMapper messageMapper,
                                                MessageEncryptionUtil encryptionUtil) {
        this.clientProvider = clientProvider;
        this.properties = properties;
        this.messageMapper = messageMapper;
        this.encryptionUtil = encryptionUtil;
        ensureIndex();
    }

    private ElasticsearchClient client() {
        return clientProvider.getIfAvailable();
    }

    private String indexName() {
        return properties.getEs().getIndexName();
    }

    private void ensureIndex() {
        ElasticsearchClient client = client();
        if (client == null) {
            return;
        }
        try {
            String index = indexName();
            boolean exists = client.indices().exists(e -> e.index(index)).value();
            if (!exists) {
                client.indices().create(c -> c.index(index).withJson(new StringReader(INDEX_MAPPING)));
                log.info("ES 索引已创建: {}（cjk 分析器）", index);
            }
            ready = true;
            log.info("ES 消息索引就绪: {}", index);
        } catch (Exception e) {
            ready = false;
            log.warn("ES 索引初始化失败，消息检索将降级走 MySQL: {}", e.getMessage());
        }
    }

    @Override
    public boolean available() {
        if (!ready) {
            return false;
        }
        return client() != null;
    }

    @Override
    public void index(ImMessage message) {
        if (!available() || message == null || message.getId() == null) {
            return;
        }
        try {
            client().index(i -> i.index(indexName())
                    .id(String.valueOf(message.getId()))
                    .document(toDocument(message)));
        } catch (Exception e) {
            log.warn("写入消息索引失败: msgId={}, msg={}", message.getId(), e.getMessage());
        }
    }

    @Override
    public void delete(Long messageId) {
        if (!available() || messageId == null) {
            return;
        }
        try {
            ImMessage message = messageMapper.selectImMessageById(messageId);
            if (message == null) {
                // 源数据已被物理清理（归档任务），索引里不必留孤儿标记
                client().delete(d -> d.index(indexName()).id(String.valueOf(messageId)));
                return;
            }
            // 标记删除而不是物理删：文档保留可追溯，content 置空，搜索侧按 deleted=false 过滤
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("messageId", message.getId());
            doc.put("conversationId", message.getConversationId());
            doc.put("senderId", message.getSenderId());
            doc.put("messageType", message.getMessageType());
            doc.put("fileName", message.getFileName());
            doc.put("content", "");
            if (message.getCreateTime() != null) {
                doc.put("createTime", message.getCreateTime().format(TIME_FORMAT));
            }
            doc.put("revoked", message.getIsRevoked() != null && message.getIsRevoked() != 0);
            doc.put("deleted", true);
            client().index(i -> i.index(indexName()).id(String.valueOf(message.getId())).document(doc));
        } catch (Exception e) {
            log.warn("标记删除消息索引失败: msgId={}, msg={}", messageId, e.getMessage());
        }
    }

    @Override
    public long rebuildAll() {
        if (!available()) {
            return 0L;
        }
        int batchSize = Math.max(100, properties.getEs().getRebuildBatchSize());
        long total = 0L;
        int offset = 0;
        while (true) {
            List<ImMessage> batch = messageMapper.selectList(Wrappers.<ImMessage>lambdaQuery()
                    .orderByAsc(ImMessage::getId)
                    .last("limit " + batchSize + " offset " + offset));
            if (batch.isEmpty()) {
                break;
            }
            for (ImMessage message : batch) {
                index(message);
                total++;
            }
            offset += batch.size();
            if (batch.size() < batchSize) {
                break;
            }
        }
        log.info("ES 消息索引重建完成，共写入 {} 条", total);
        return total;
    }

    @Override
    public long indexedCount() {
        if (!available()) {
            return -1L;
        }
        try {
            CountResponse response = client().count(c -> c.index(indexName()));
            return response.count();
        } catch (Exception e) {
            return -1L;
        }
    }

    /**
     * 消息 -> 索引文档（content 存明文以便分词；解密失败时退回原值）
     */
    private Map<String, Object> toDocument(ImMessage message) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("messageId", message.getId());
        doc.put("conversationId", message.getConversationId());
        doc.put("senderId", message.getSenderId());
        doc.put("messageType", message.getMessageType());
        doc.put("content", plainContent(message.getContent()));
        doc.put("fileName", message.getFileName());
        if (message.getCreateTime() != null) {
            doc.put("createTime", message.getCreateTime().format(TIME_FORMAT));
        }
        doc.put("revoked", message.getIsRevoked() != null && message.getIsRevoked() != 0);
        doc.put("deleted", message.getIsDeleted() != null && message.getIsDeleted() != 0);
        return doc;
    }

    private String plainContent(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        try {
            String plain = encryptionUtil.decryptMessage(raw);
            return plain != null ? plain : raw;
        } catch (Exception e) {
            return raw;
        }
    }
}
