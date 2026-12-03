package com.itxinfei.xfim.im.search.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.config.ImSearchProperties;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.search.ImMessageIndexService;
import com.itxinfei.xfim.im.search.ImMessageSearchService;
import com.itxinfei.xfim.im.security.ImConversationAccessHelper;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;
import com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 消息检索实现：Elasticsearch 优先，异常或未启用时自动降级到 MySQL LIKE
 *
 * @author itxinfei
 */
@Service
public class ImMessageSearchServiceImpl implements ImMessageSearchService {

    private static final Logger log = LoggerFactory.getLogger(ImMessageSearchServiceImpl.class);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final ObjectMapper JSON = new ObjectMapper();

    private final ObjectProvider<ElasticsearchClient> clientProvider;
    private final ImSearchProperties properties;
    private final ImMessageIndexService indexService;
    private final ImMessageMapper messageMapper;
    private final ImSysUserMapper userMapper;
    private final MessageEncryptionUtil encryptionUtil;
    private final ImConversationAccessHelper accessHelper;

    public ImMessageSearchServiceImpl(ObjectProvider<ElasticsearchClient> clientProvider,
                                      ImSearchProperties properties,
                                      ImMessageIndexService indexService,
                                      ImMessageMapper messageMapper,
                                      ImSysUserMapper userMapper,
                                      MessageEncryptionUtil encryptionUtil,
                                      ImConversationAccessHelper accessHelper) {
        this.clientProvider = clientProvider;
        this.properties = properties;
        this.indexService = indexService;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.encryptionUtil = encryptionUtil;
        this.accessHelper = accessHelper;
    }

    @Override
    public String engine() {
        return indexService.available() ? "es" : "mysql";
    }

    @Override
    public ImMessageSearchResultVO search(Long conversationId, String keyword, String messageType, Long senderId,
                                          LocalDateTime startTime, LocalDateTime endTime, Integer pageNum,
                                          Integer pageSize, Boolean includeRevoked, Boolean exactMatch, Long userId) {
        int pn = Optional.ofNullable(pageNum).filter(p -> p >= 1).orElse(1);
        int ps = Optional.ofNullable(pageSize).filter(p -> p > 0)
                .map(p -> Math.min(p, SystemConstants.MAX_PAGE_SIZE))
                .orElse(SystemConstants.DEFAULT_PAGE_SIZE);
        boolean includeRev = Boolean.TRUE.equals(includeRevoked);
        boolean exact = Boolean.TRUE.equals(exactMatch);

        // 指定会话检索必须校验成员身份：否则拿到 conversationId 的任何登录用户都能读到别人的聊天记录
        if (conversationId != null && !accessHelper.isMember(userId, conversationId)) {
            throw new BusinessException(403, "无权访问此会话");
        }

        // 数据隔离：未指定会话时，只在当前用户参与的会话内检索
        List<Long> allowedConversationIds = null;
        if (conversationId == null) {
            allowedConversationIds = accessHelper.conversationIdsOf(userId);
            if (allowedConversationIds.isEmpty()) {
                ImMessageSearchResultVO empty = new ImMessageSearchResultVO();
                empty.setTotal(0);
                empty.setPageNum(pn);
                empty.setPageSize(ps);
                empty.setTotalPages(0);
                empty.setItems(new ArrayList<>());
                return empty;
            }
        }

        ElasticsearchClient client = clientProvider.getIfAvailable();
        if (client != null && indexService.available()) {
            try {
                return searchByEs(client, conversationId, keyword, messageType, senderId, startTime, endTime,
                        pn, ps, includeRev, exact, userId, allowedConversationIds);
            } catch (Exception e) {
                log.warn("ES 检索失败，降级 MySQL: {}", e.getMessage());
            }
        }
        if (conversationId == null) {
            return searchByMysqlScoped(allowedConversationIds, keyword, messageType, senderId, startTime, endTime,
                    pn, ps, includeRev, exact, userId);
        }
        return searchByMysql(conversationId, keyword, messageType, senderId, startTime, endTime,
                pn, ps, includeRev, exact, userId);
    }

    // ==================== Elasticsearch ====================

    private ImMessageSearchResultVO searchByEs(ElasticsearchClient client, Long conversationId, String keyword,
                                               String messageType, Long senderId, LocalDateTime startTime,
                                               LocalDateTime endTime, int pageNum, int pageSize,
                                               boolean includeRevoked, boolean exactMatch, Long userId,
                                               List<Long> allowedConversationIds)
            throws Exception {
        int offset = (pageNum - 1) * pageSize;
        String queryJson = buildQueryJson(conversationId, keyword, messageType, senderId,
                startTime, endTime, includeRevoked, exactMatch, allowedConversationIds);

        @SuppressWarnings("rawtypes")
        SearchResponse<Map> response = client.search(s -> s
                        .index(properties.getEs().getIndexName())
                        .from(offset)
                        .size(pageSize)
                        .trackTotalHits(t -> t.enabled(true))
                        .query(q -> q.withJson(new StringReader(queryJson)))
                        .highlight(h -> h.fields(co.elastic.clients.util.NamedValue.of("content", HighlightField.of(hf -> hf
                                .preTags("<em>")
                                .postTags("</em>")
                                .fragmentSize(100)
                                .numberOfFragments(1)
                                .noMatchSize(100)))))
                        .sort(so -> so.field(f -> f.field("createTime").order(SortOrder.Desc))),
                Map.class);

        long total = response.hits().total() != null ? response.hits().total().value() : 0L;
        List<Long> ids = new ArrayList<>();
        Map<Long, String> highlights = new HashMap<>();
        for (Hit<Map> hit : response.hits().hits()) {
            if (hit.id() == null) {
                continue;
            }
            Long id = Long.parseLong(hit.id());
            ids.add(id);
            List<String> fragments = hit.highlight() != null ? hit.highlight().get("content") : null;
            if (fragments != null && !fragments.isEmpty()) {
                highlights.put(id, fragments.get(0));
            }
        }

        List<ImMessage> messages = loadByIds(ids);
        List<ImMessageSearchResultVO.SearchResultItem> items = buildItems(messages, highlights, keyword, userId);

        ImMessageSearchResultVO vo = new ImMessageSearchResultVO();
        vo.setTotal((int) total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setTotalPages(pageSize > 0 ? (int) Math.ceil((double) total / pageSize) : 0);
        vo.setItems(items);
        return vo;
    }

    /**
     * 组装 ES 查询 DSL（布尔查询：must 关键词 + filter 结构化条件）
     */
    private String buildQueryJson(Long conversationId, String keyword, String messageType, Long senderId,
                                  LocalDateTime startTime, LocalDateTime endTime, boolean includeRevoked,
                                  boolean exactMatch, List<Long> allowedConversationIds) throws Exception {
        String must;
        if (keyword == null || keyword.isBlank()) {
            must = "{\"match_all\":{}}";
        } else if (exactMatch) {
            must = "{\"term\":{\"content.exact\":" + JSON.writeValueAsString(keyword) + "}}";
        } else {
            // 默认 OR 匹配：im_cjk 会把 upload-probe 切成 upload / probe，而字段里 upload-probe.png 切成
            // upload / probe.png，一旦要求 "所有 token 全中" 就一条也搜不到，所以只做宽召回，靠高亮提示命中原因
            must = "{\"match\":{\"content\":{\"query\":" + JSON.writeValueAsString(keyword) + "}}}";
        }

        List<String> filters = new ArrayList<>();
        if (conversationId != null) {
            filters.add("{\"term\":{\"conversationId\":" + conversationId + "}}");
        } else if (allowedConversationIds != null && !allowedConversationIds.isEmpty()) {
            StringBuilder terms = new StringBuilder("{\"terms\":{\"conversationId\":[");
            for (int i = 0; i < allowedConversationIds.size(); i++) {
                if (i > 0) {
                    terms.append(',');
                }
                terms.append(allowedConversationIds.get(i));
            }
            terms.append("]}}");
            filters.add(terms.toString());
        }
        if (senderId != null) {
            filters.add("{\"term\":{\"senderId\":" + senderId + "}}");
        }
        if (messageType != null && !messageType.isBlank()) {
            filters.add("{\"term\":{\"messageType\":" + JSON.writeValueAsString(messageType) + "}}");
        }
        if (!includeRevoked) {
            filters.add("{\"term\":{\"revoked\":false}}");
        }
        filters.add("{\"term\":{\"deleted\":false}}");
        if (startTime != null || endTime != null) {
            StringBuilder range = new StringBuilder("{\"range\":{\"createTime\":{");
            boolean first = true;
            if (startTime != null) {
                range.append("\"gte\":\"").append(startTime.format(TIME_FORMAT)).append("\"");
                first = false;
            }
            if (endTime != null) {
                if (!first) {
                    range.append(',');
                }
                range.append("\"lte\":\"").append(endTime.format(TIME_FORMAT)).append("\"");
            }
            range.append("}}}");
            filters.add(range.toString());
        }

        return "{\"bool\":{\"must\":[" + must + "],\"filter\":[" + String.join(",", filters) + "]}}";
    }

    // ==================== MySQL 兜底 ====================

    private ImMessageSearchResultVO searchByMysql(Long conversationId, String keyword, String messageType,
                                                  Long senderId, LocalDateTime startTime, LocalDateTime endTime,
                                                  int pageNum, int pageSize, boolean includeRevoked,
                                                  boolean exactMatch, Long userId) {
        int offset = (pageNum - 1) * pageSize;

        int total = messageMapper.countSearchResults(conversationId, keyword, messageType,
                senderId, startTime, endTime, includeRevoked, exactMatch);

        List<ImMessage> messages = messageMapper.searchMessages(conversationId, keyword, messageType,
                senderId, startTime, endTime, includeRevoked, exactMatch, offset, pageSize);

        List<ImMessageSearchResultVO.SearchResultItem> items = buildItems(messages, null, keyword, userId);

        ImMessageSearchResultVO vo = new ImMessageSearchResultVO();
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setTotalPages((int) Math.ceil((double) total / pageSize));
        vo.setItems(items);
        return vo;
    }

    /**
     * MySQL 兜底 + 会话白名单（未指定会话的全局检索走这里，避免跨用户泄露）
     */
    private ImMessageSearchResultVO searchByMysqlScoped(List<Long> allowedConversationIds, String keyword,
                                                        String messageType, Long senderId, LocalDateTime startTime,
                                                        LocalDateTime endTime, int pageNum, int pageSize,
                                                        boolean includeRevoked, boolean exactMatch, Long userId) {
        int offset = (pageNum - 1) * pageSize;
        LambdaQueryWrapper<ImMessage> wrapper = Wrappers.lambdaQuery();
        wrapper.in(ImMessage::getConversationId, allowedConversationIds)
                .eq(ImMessage::getIsDeleted, 0);
        if (!includeRevoked) {
            wrapper.eq(ImMessage::getIsRevoked, 0);
        }
        if (keyword != null && !keyword.isBlank()) {
            if (exactMatch) {
                wrapper.eq(ImMessage::getContent, keyword);
            } else {
                wrapper.like(ImMessage::getContent, keyword);
            }
        }
        if (messageType != null && !messageType.isBlank()) {
            wrapper.eq(ImMessage::getMessageType, messageType);
        }
        if (senderId != null) {
            wrapper.eq(ImMessage::getSenderId, senderId);
        }
        if (startTime != null) {
            wrapper.ge(ImMessage::getCreateTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(ImMessage::getCreateTime, endTime);
        }
        Long counted = messageMapper.selectCount(wrapper);
        int total = counted == null ? 0 : counted.intValue();

        wrapper.orderByDesc(ImMessage::getCreateTime).last("limit " + offset + "," + pageSize);
        List<ImMessage> messages = messageMapper.selectList(wrapper);
        List<ImMessageSearchResultVO.SearchResultItem> items = buildItems(messages, null, keyword, userId);

        ImMessageSearchResultVO vo = new ImMessageSearchResultVO();
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setTotalPages((int) Math.ceil((double) total / pageSize));
        vo.setItems(items);
        return vo;
    }

    // ==================== 公共 ====================

    private List<ImMessage> loadByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<ImMessage> messages = messageMapper.selectImMessageListByIds(ids);
        Map<Long, ImMessage> byId = new LinkedHashMap<>();
        for (ImMessage message : messages) {
            byId.put(message.getId(), message);
        }
        List<ImMessage> ordered = new ArrayList<>(ids.size());
        for (Long id : ids) {
            ImMessage message = byId.get(id);
            if (message != null) {
                ordered.add(message);
            }
        }
        return ordered;
    }

    private List<ImMessageSearchResultVO.SearchResultItem> buildItems(List<ImMessage> messages,
                                                                      Map<Long, String> highlights,
                                                                      String keyword, Long userId) {
        Set<Long> senderIds = new HashSet<>();
        for (ImMessage message : messages) {
            if (message.getSenderId() != null) {
                senderIds.add(message.getSenderId());
            }
        }
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!senderIds.isEmpty()) {
            List<SysUser> users = userMapper.selectImUserListByIds(new ArrayList<>(senderIds));
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        List<ImMessageSearchResultVO.SearchResultItem> items = new ArrayList<>(messages.size());
        for (ImMessage message : messages) {
            ImMessageSearchResultVO.SearchResultItem item = new ImMessageSearchResultVO.SearchResultItem();
            item.setId(message.getId());
            item.setConversationId(message.getConversationId());
            item.setSenderId(message.getSenderId());
            item.setType(message.getMessageType());
            item.setSendTime(message.getCreateTime());

            String plainContent = decrypt(message.getContent());
            item.setContent(plainContent);

            String snippet = highlights != null ? highlights.get(message.getId()) : null;
            if (snippet == null && keyword != null && !keyword.isEmpty()) {
                snippet = generateHighlightSnippet(plainContent, keyword, 100);
            }
            item.setHighlightSnippet(snippet);

            SysUser sender = userMap.get(message.getSenderId());
            item.setSenderName(sender != null ? sender.getNickName() : "未知用户");
            if (sender != null) {
                item.setSenderAvatar(sender.getAvatar());
            }
            item.setIsSelf(message.getSenderId() != null && message.getSenderId().equals(userId));
            items.add(item);
        }
        return items;
    }

    private String decrypt(String content) {
        if (content == null) {
            return "";
        }
        try {
            String plain = encryptionUtil.decryptMessage(content);
            return plain != null ? plain : content;
        } catch (Exception e) {
            return content;
        }
    }

    private String generateHighlightSnippet(String content, String keyword, int snippetLength) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String lowerContent = content.toLowerCase();
        String lowerKeyword = keyword.toLowerCase();
        int keywordIndex = lowerContent.indexOf(lowerKeyword);
        if (keywordIndex == -1) {
            return content.length() > snippetLength ? content.substring(0, snippetLength) + "..." : content;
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
}
