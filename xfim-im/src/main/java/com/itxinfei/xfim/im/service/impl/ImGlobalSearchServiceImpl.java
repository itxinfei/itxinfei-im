package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.constant.SystemConstants;

import static com.itxinfei.xfim.im.constant.SystemConstants.*;
import com.itxinfei.xfim.im.dto.search.GlobalSearchRequest;
import com.itxinfei.xfim.im.domain.*;
import com.itxinfei.xfim.im.mapper.*;
import com.itxinfei.xfim.im.service.ImGlobalSearchService;
import com.itxinfei.xfim.im.util.ImRedisUtil;
import com.itxinfei.xfim.im.util.MessageEncryptionUtil;
import com.itxinfei.xfim.im.vo.search.GlobalSearchResultVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 全局搜索服务实现
 * 整合各个模块的搜索功能，提供统一搜索入口
 *
 * @author itxinfei
 */
@Service
public class ImGlobalSearchServiceImpl implements ImGlobalSearchService {

    private static final Logger log = LoggerFactory.getLogger(ImGlobalSearchServiceImpl.class);

    private static final int MAX_RESULTS_PER_TYPE = 20;
    private static final String SEARCH_KEYWORDS_KEY = "search:keywords:";
    private static final int MAX_KEYWORDS_COUNT = 10;

    private final ImMessageMapper messageMapper;
    private final ImSysUserMapper userMapper;
    private final ImFriendMapper friendMapper;
    private final ImGroupMapper groupMapper;
    private final ImGroupMemberMapper groupMemberMapper;
    private final ImFileAssetMapper fileAssetMapper;
    private final ImTodoItemMapper todoItemMapper;
    private final ImTaskMapper taskMapper;
    private final ImDocumentMapper documentMapper;
    private final ImScheduleEventMapper scheduleEventMapper;
    private final ImConversationMapper conversationMapper;
    private final MessageEncryptionUtil encryptionUtil;
    private final ImRedisUtil redisUtil;
    private final com.itxinfei.xfim.im.security.ImConversationAccessHelper accessHelper;
    private final com.itxinfei.xfim.im.search.ImMessageSearchService messageSearchService;

    /**
     * 构造器注入依赖
     */
    public ImGlobalSearchServiceImpl(ImMessageMapper messageMapper,
                                      ImSysUserMapper userMapper,
                                      ImFriendMapper friendMapper,
                                      ImGroupMapper groupMapper,
                                      ImGroupMemberMapper groupMemberMapper,
                                      ImFileAssetMapper fileAssetMapper,
                                      ImTodoItemMapper todoItemMapper,
                                      ImTaskMapper taskMapper,
                                      ImDocumentMapper documentMapper,
                                      ImScheduleEventMapper scheduleEventMapper,
                                      ImConversationMapper conversationMapper,
                                      MessageEncryptionUtil encryptionUtil,
                                      ImRedisUtil redisUtil,
                                      com.itxinfei.xfim.im.security.ImConversationAccessHelper accessHelper,
                                      com.itxinfei.xfim.im.search.ImMessageSearchService messageSearchService) {
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.friendMapper = friendMapper;
        this.groupMapper = groupMapper;
        this.groupMemberMapper = groupMemberMapper;
        this.fileAssetMapper = fileAssetMapper;
        this.todoItemMapper = todoItemMapper;
        this.taskMapper = taskMapper;
        this.documentMapper = documentMapper;
        this.scheduleEventMapper = scheduleEventMapper;
        this.conversationMapper = conversationMapper;
        this.encryptionUtil = encryptionUtil;
        this.redisUtil = redisUtil;
        this.accessHelper = accessHelper;
        this.messageSearchService = messageSearchService;
    }

    @Override
    public GlobalSearchResultVO globalSearch(GlobalSearchRequest request, Long userId) {
        if (!StringUtils.hasText(request.getKeyword())) {
            return new GlobalSearchResultVO();
        }

        String keyword = request.getKeyword().trim();
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);

        // 保存搜索关键词
        saveSearchKeyword(keyword, userId);

        // 根据搜索类型决定搜索哪些内容
        String searchType = request.getSearchType();
        if (CONVERSATION_FILTER_ALL.equals(searchType) || searchType == null) {
            // 搜索所有类型
            result.setMessages(searchMessagesList(keyword, userId));
            result.setContacts(searchContactsList(keyword, userId));
            result.setGroups(searchGroupsList(keyword, null));
            result.setFiles(searchFilesList(keyword, null));
            result.setWorkbenchItems(searchWorkbenchList(keyword, null));
        } else {
            switch (searchType) {
                case "message":
                    result.setMessages(searchMessagesList(keyword, userId));
                    break;
                case "contact":
                    result.setContacts(searchContactsList(keyword, userId));
                    break;
                case "group":
                    result.setGroups(searchGroupsList(keyword, null));
                    break;
                case "file":
                    result.setFiles(searchFilesList(keyword, null));
                    break;
                case "workbench":
                    result.setWorkbenchItems(searchWorkbenchList(keyword, null));
                    break;
                default:
                    result.setMessages(searchMessagesList(keyword, userId));
                    break;
            }
        }

        // 统计各类型结果数量
        Map<String, Integer> counts = new HashMap<>();
        counts.put("messages", result.getMessages() != null ? result.getMessages().size() : 0);
        counts.put("contacts", result.getContacts() != null ? result.getContacts().size() : 0);
        counts.put("groups", result.getGroups() != null ? result.getGroups().size() : 0);
        counts.put("files", result.getFiles() != null ? result.getFiles().size() : 0);
        counts.put("workbench", result.getWorkbenchItems() != null ? result.getWorkbenchItems().size() : 0);
        result.setCounts(counts);

        return result;
    }

    @Override
    public GlobalSearchResultVO searchMessages(String keyword, Long userId) {
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);
        result.setMessages(searchMessagesList(keyword, userId));
        return result;
    }

    @Override
    public GlobalSearchResultVO searchContacts(String keyword, Long userId) {
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);
        result.setContacts(searchContactsList(keyword, userId));
        return result;
    }

    @Override
    public GlobalSearchResultVO searchGroups(String keyword, Long userId) {
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);
        result.setGroups(searchGroupsList(keyword, userId));
        return result;
    }

    @Override
    public GlobalSearchResultVO searchFiles(String keyword, Long userId) {
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);
        result.setFiles(searchFilesList(keyword, userId));
        return result;
    }

    @Override
    public GlobalSearchResultVO searchWorkbench(String keyword, Long userId) {
        GlobalSearchResultVO result = new GlobalSearchResultVO();
        result.setKeyword(keyword);
        result.setWorkbenchItems(searchWorkbenchList(keyword, userId));
        return result;
    }

    /**
     * 搜索消息列表
     */
    private List<GlobalSearchResultVO.MessageResult> searchMessagesList(String keyword, Long userId) {
        try {
            // 数据隔离：只在当前用户参与的会话内搜索
            List<Long> allowedConversationIds = accessHelper.conversationIdsOf(userId);
            if (allowedConversationIds.isEmpty()) {
                return new ArrayList<>();
            }
            // 消息内容已加密落库（content 为密文），LIKE 检索失效，统一走检索服务：
            // ES 索引里存的是解密后的明文，MySQL 兜底分支也带会话白名单。
            com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO searched = messageSearchService.search(
                    null, keyword, null, null, null, null,
                    1, MAX_RESULTS_PER_TYPE, false, false, userId);
            List<com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO.SearchResultItem> items =
                    (searched == null || searched.getItems() == null) ? new ArrayList<>() : searched.getItems();
            if (items.isEmpty()) {
                return new ArrayList<>();
            }

            // 获取会话信息用于显示
            Map<Long, ImConversation> conversationMap = new HashMap<>();
            List<Long> conversationIds = items.stream()
                .map(com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO.SearchResultItem::getConversationId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
            if (!conversationIds.isEmpty()) {
                List<ImConversation> conversations = conversationMapper.selectBatchIds(conversationIds);
                conversationMap.putAll(conversations.stream()
                    .collect(Collectors.toMap(ImConversation::getId, c -> c)));
            }

            // 获取用户信息
            Set<Long> userIds = new HashSet<>();
            userIds.addAll(items.stream()
                .map(com.itxinfei.xfim.im.vo.message.ImMessageSearchResultVO.SearchResultItem::getSenderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));
            userIds.addAll(conversationMap.values().stream()
                .map(ImConversation::getTargetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));

            Map<Long, SysUser> userMap = new HashMap<>();
            if (!userIds.isEmpty()) {
                List<SysUser> users = userMapper.selectImUserListByIds(new ArrayList<>(userIds));
                userMap.putAll(users.stream()
                    .collect(Collectors.toMap(SysUser::getUserId, u -> u)));
            }

            return items.stream()
                .limit(MAX_RESULTS_PER_TYPE)
                .map(item -> {
                    GlobalSearchResultVO.MessageResult result = new GlobalSearchResultVO.MessageResult();
                    result.setId(item.getId());
                    result.setConversationId(item.getConversationId());

                    // 获取会话名称
                    ImConversation conv = conversationMap.get(item.getConversationId());
                    if (conv != null) {
                        result.setConversationName(conv.getType().equals(CONVERSATION_TYPE_GROUP) ?
                            conv.getName() : getPrivateConversationName(conv, userMap));
                    }

                    result.setSenderId(item.getSenderId());
                    SysUser sender = userMap.get(item.getSenderId());
                    result.setSenderName(sender != null ?
                        (sender.getNickName() != null ? sender.getNickName() : sender.getUserName())
                        : (item.getSenderName() != null ? item.getSenderName() : "未知"));

                    // 检索服务返回的 content 已是解密后的明文，这里只做关键词高亮
                    result.setContent(highlightKeyword(item.getContent(), keyword));
                    result.setMessageType(item.getType());
                    result.setSendTime(item.getSendTime() == null ? null : formatTime(item.getSendTime()));
                    return result;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("搜索消息失败: keyword={}", keyword, e);
            return new ArrayList<>();
        }
    }

    /**
     * 搜索联系人列表
     */
    private List<GlobalSearchResultVO.ContactResult> searchContactsList(String keyword, Long userId) {
        try {
            // 搜索用户（按用户名、昵称、手机号）
            LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.and(wrapper -> wrapper
                .like(SysUser::getUserName, keyword)
                .or()
                .like(SysUser::getNickName, keyword)
                .or()
                .like(SysUser::getPhonenumber, keyword)
            )
            .orderByDesc(SysUser::getCreateTime)
            .last("LIMIT " + MAX_RESULTS_PER_TYPE);

            List<SysUser> users = userMapper.selectImUserByKeyword(keyword);

            // 获取好友关系
            Set<Long> friendIds = new HashSet<>();
            if (userId != null) {
                ImFriend friendQuery = new ImFriend();
                friendQuery.setUserId(userId);
                friendQuery.setIsDeleted(0);
                List<ImFriend> friends = friendMapper.selectImFriendList(friendQuery);
                friendIds = new HashSet<>();
                for (ImFriend friend : friends) {
                    friendIds.add(friend.getFriendId());
                }
            }

            Set<Long> finalFriendIds = friendIds;
            return users.stream()
                .limit(MAX_RESULTS_PER_TYPE)
                .map(user -> {
                    GlobalSearchResultVO.ContactResult result = new GlobalSearchResultVO.ContactResult();
                    result.setUserId(user.getUserId());
                    result.setUserName(user.getUserName());
                    result.setNickname(user.getNickName());
                    result.setAvatar(user.getAvatar());
                    result.setDepartment(user.getDepartment());
                    result.setPosition(user.getPosition());
                    result.setMobile(finalFriendIds.contains(user.getUserId())
                            ? user.getPhonenumber()
                            : maskMobile(user.getPhonenumber()));
                    result.setIsFriend(finalFriendIds.contains(user.getUserId()));
                    return result;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("搜索联系人失败: keyword={}", keyword, e);
            return new ArrayList<>();
        }
    }

    /**
     * 非好友手机号脱敏：138****8001
     */
    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    /**
     * 搜索群组列表
     */
    private List<GlobalSearchResultVO.GroupResult> searchGroupsList(String keyword, Long userId) {
        try {
            // 搜索群组（按群组名称）
            ImGroup queryWrapper = new ImGroup();
            queryWrapper.setName(keyword);
            List<ImGroup> groups = groupMapper.selectImGroupList(queryWrapper);

            return groups.stream()
                .limit(MAX_RESULTS_PER_TYPE)
                .map(group -> {
                    GlobalSearchResultVO.GroupResult result = new GlobalSearchResultVO.GroupResult();
                    result.setGroupId(group.getId());
                    result.setGroupName(group.getName());
                    result.setAvatar(group.getAvatar());
                    result.setMemberCount(group.getMemberCount());
                    result.setDescription(group.getDescription());
                    return result;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("搜索群组失败: keyword={}", keyword, e);
            return new ArrayList<>();
        }
    }

    /**
     * 搜索文件列表
     */
    private List<GlobalSearchResultVO.FileResult> searchFilesList(String keyword, Long userId) {
        try {
            // 搜索文件资产
            LambdaQueryWrapper<ImFileAsset> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.like(ImFileAsset::getFileName, keyword)
                .orderByDesc(ImFileAsset::getCreateTime)
                .last("LIMIT " + MAX_RESULTS_PER_TYPE);

            List<ImFileAsset> files = fileAssetMapper.selectList(queryWrapper);

            // 获取用户信息
            Set<Long> uploaderIds = files.stream()
                .map(ImFileAsset::getUploaderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

            Map<Long, SysUser> userMap = new HashMap<>();
            if (!uploaderIds.isEmpty()) {
                List<SysUser> users = userMapper.selectImUserListByIds(new ArrayList<>(uploaderIds));
                userMap.putAll(users.stream()
                    .collect(Collectors.toMap(SysUser::getUserId, u -> u)));
            }

            return files.stream()
                .limit(MAX_RESULTS_PER_TYPE)
                .map(file -> {
                    GlobalSearchResultVO.FileResult result = new GlobalSearchResultVO.FileResult();
                    result.setFileId(file.getId());
                    result.setFileName(file.getFileName());
                    result.setFileType(file.getFileType());
                    result.setFileSize(file.getFileSize());
                    result.setUploaderId(file.getUploaderId());
                    SysUser uploader = userMap.get(file.getUploaderId());
                    result.setUploaderName(uploader != null ?
                        (uploader.getNickName() != null ? uploader.getNickName() : uploader.getUserName()) : "未知");
                    result.setUploadTime(formatTime(file.getCreateTime()));
                    return result;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("搜索文件失败: keyword={}", keyword, e);
            return new ArrayList<>();
        }
    }

    /**
     * 搜索工作台内容
     */
    private List<GlobalSearchResultVO.WorkbenchResult> searchWorkbenchList(String keyword, Long userId) {
        List<GlobalSearchResultVO.WorkbenchResult> results = new ArrayList<>();

        try {
            // 搜索待办事项
            ImTodoItem todoQuery = new ImTodoItem();
            todoQuery.setTitle(keyword);
            List<ImTodoItem> todos = todoItemMapper.selectImTodoItemList(todoQuery);

            todos.forEach(todo -> {
                GlobalSearchResultVO.WorkbenchResult result = new GlobalSearchResultVO.WorkbenchResult();
                result.setContentType("todo");
                result.setContentId(todo.getId());
                result.setTitle(highlightKeyword(todo.getTitle(), keyword));
                result.setDescription(todo.getDescription());
                result.setStatus(todo.getStatus());
                result.setCreateTime(formatTime(todo.getCreateTime()));
                result.setDueTime(formatTime(todo.getDueDate()));
                results.add(result);
            });
        } catch (Exception e) {
            log.error("搜索待办事项失败: keyword={}", keyword, e);
        }

        try {
            // 搜索任务
            ImTask taskQuery = new ImTask();
            taskQuery.setTitle(keyword);
            List<ImTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<ImTask>()
                .like(ImTask::getTitle, keyword)
                .or().like(ImTask::getDescription, keyword)
                .last("LIMIT 5"));

            tasks.forEach(task -> {
                GlobalSearchResultVO.WorkbenchResult result = new GlobalSearchResultVO.WorkbenchResult();
                result.setContentType("task");
                result.setContentId(task.getId());
                result.setTitle(highlightKeyword(task.getTitle(), keyword));
                result.setDescription(task.getDescription());
                result.setStatus(task.getStatus());
                result.setPriority(task.getPriority() != null ? task.getPriority().toString() : "");
                result.setCreateTime(formatTime(task.getCreateTime()));
                result.setDueTime(formatTime(task.getDueDate()));
                results.add(result);
            });
        } catch (Exception e) {
            log.error("搜索任务失败: keyword={}", keyword, e);
        }

        try {
            // 搜索文档
            LambdaQueryWrapper<ImDocument> docQuery = new LambdaQueryWrapper<>();
            docQuery.like(ImDocument::getTitle, keyword)
                .or().like(ImDocument::getContent, keyword)
                .last("LIMIT 5");
            List<ImDocument> docs = documentMapper.selectList(docQuery);

            docs.forEach(doc -> {
                GlobalSearchResultVO.WorkbenchResult result = new GlobalSearchResultVO.WorkbenchResult();
                result.setContentType("document");
                result.setContentId(doc.getId());
                result.setTitle(highlightKeyword(doc.getTitle(), keyword));
                result.setDescription(truncateText(doc.getContent(), 100));
                result.setStatus(doc.getStatus());
                result.setCreateTime(formatTime(doc.getCreateTime()));
                results.add(result);
            });
        } catch (Exception e) {
            log.error("搜索文档失败: keyword={}", keyword, e);
        }

        try {
            // 搜索日程
            LambdaQueryWrapper<ImScheduleEvent> scheduleQuery = new LambdaQueryWrapper<>();
            scheduleQuery.like(ImScheduleEvent::getTitle, keyword)
                .or().like(ImScheduleEvent::getDescription, keyword)
                .last("LIMIT 5");
            List<ImScheduleEvent> schedules = scheduleEventMapper.selectList(scheduleQuery);

            schedules.forEach(schedule -> {
                GlobalSearchResultVO.WorkbenchResult result = new GlobalSearchResultVO.WorkbenchResult();
                result.setContentType("schedule");
                result.setContentId(schedule.getId());
                result.setTitle(highlightKeyword(schedule.getTitle(), keyword));
                result.setDescription(schedule.getDescription());
                result.setCreateTime(formatTime(schedule.getCreateTime()));
                results.add(result);
            });
        } catch (Exception e) {
            log.error("搜索日程失败: keyword={}", keyword, e);
        }

        return results.stream()
            .limit(MAX_RESULTS_PER_TYPE)
            .collect(Collectors.toList());
    }

    /**
     * 解密消息内容
     */
    private String decryptContent(String content) {
        if (content == null) {
            return "";
        }
        try {
            return encryptionUtil.decryptMessage(content);
        } catch (Exception e) {
            return content;
        }
    }

    /**
     * 高亮关键词
     */
    private String highlightKeyword(String text, String keyword) {
        if (text == null || !StringUtils.hasText(keyword)) {
            return text;
        }
        return text.replace(keyword, "<mark>" + keyword + "</mark>");
    }

    /**
     * 截断文本
     */
    private String truncateText(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    /**
     * 获取私聊会话名称
     */
    private String getPrivateConversationName(ImConversation conv, Map<Long, SysUser> userMap) {
        if (CONVERSATION_TYPE_PRIVATE.equals(conv.getType())) {
            SysUser targetUser = userMap.get(conv.getTargetId());
            if (targetUser != null) {
                return targetUser.getNickName() != null ? targetUser.getNickName() : targetUser.getUserName();
            }
        }
        return conv.getName();
    }

    /**
     * 格式化时间
     */
    private String formatTime(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return time.format(SystemConstants.DATETIME_FORMAT_STANDARD);
    }

    /**
     * 格式化日期
     */
    private String formatTime(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(SystemConstants.DATE_FORMAT_COMPACT);
    }

    @Override
    public java.util.List<String> getHotKeywords(Long userId) {
        if (redisUtil == null) {
            return new java.util.ArrayList<>();
        }
        try {
            String key = SEARCH_KEYWORDS_KEY + userId;
            java.util.Set<String> keywords = redisUtil.zReverseRange(key, 0, MAX_KEYWORDS_COUNT - 1);
            return keywords != null ? new java.util.ArrayList<>(keywords) : new java.util.ArrayList<>();
        } catch (Exception e) {
            log.error("获取热门搜索关键词失败: userId={}", userId, e);
            return new java.util.ArrayList<>();
        }
    }

    @Override
    public void saveSearchKeyword(String keyword, Long userId) {
        if (redisUtil == null || !StringUtils.hasText(keyword)) {
            return;
        }
        try {
            String key = SEARCH_KEYWORDS_KEY + userId;
            // 使用有序集合存储，分数为时间戳
            redisUtil.zAdd(key, keyword, System.currentTimeMillis());
            // 保持最新的N个关键词
            redisUtil.zRemoveRange(key, 0, -(MAX_KEYWORDS_COUNT + 1));
        } catch (Exception e) {
            log.error("保存搜索关键词失败: userId={}, keyword={}", userId, keyword, e);
        }
    }
}
