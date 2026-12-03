package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.domain.ImAnnouncement;
import com.itxinfei.xfim.im.domain.ImAnnouncementComment;
import com.itxinfei.xfim.im.domain.ImAnnouncementLike;
import com.itxinfei.xfim.im.domain.ImAnnouncementRead;
import com.itxinfei.xfim.im.dto.announcement.ImAnnouncementCreateRequest;
import com.itxinfei.xfim.im.dto.announcement.ImAnnouncementQueryRequest;
import com.itxinfei.xfim.im.dto.announcement.ImAnnouncementUpdateRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImAnnouncementCommentMapper;
import com.itxinfei.xfim.im.mapper.ImAnnouncementLikeMapper;
import com.itxinfei.xfim.im.mapper.ImAnnouncementMapper;
import com.itxinfei.xfim.im.mapper.ImAnnouncementReadMapper;
import com.itxinfei.xfim.im.service.ImAnnouncementService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO;
import com.itxinfei.xfim.im.vo.announcement.ImAnnouncementVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 公告管理服务实现
 *
 * @author itxinfei
 */
@Service
public class ImAnnouncementServiceImpl implements ImAnnouncementService {

    /** 一级评论的父ID（根评论） */
    private static final Long ROOT_PARENT_ID = 0L;
    /** 未删除状态 */
    private static final int NOT_DELETED = 0;
    /** 已删除状态 */
    private static final int DELETED = 1;

    private static final Logger log = LoggerFactory.getLogger(ImAnnouncementServiceImpl.class);

    /** 公告草稿状态 */
    private static final String STATUS_DRAFT = "DRAFT";
    /** 公告已发布状态 */
    private static final String STATUS_PUBLISHED = "PUBLISHED";
    /** 公告已过期状态 */
    private static final String STATUS_EXPIRED = "EXPIRED";
    /** 公告已撤回状态 */
    private static final String STATUS_WITHDRAWN = "WITHDRAWN";
    /** 系统公告类型 */
    private static final String TYPE_SYSTEM = "SYSTEM";
    /** 部门公告类型 */
    private static final String TYPE_DEPARTMENT = "DEPARTMENT";
    /** 项目公告类型 */
    private static final String TYPE_PROJECT = "PROJECT";
    /** 全部目标类型 */
    private static final String TARGET_TYPE_ALL = "ALL";
    /** 指定角色目标类型 */
    private static final String TARGET_TYPE_ROLE = "ROLE";
    /** 指定用户目标类型 */
    private static final String TARGET_TYPE_USER = "USER";
    /** 普通优先级 */
    private static final int PRIORITY_NORMAL = 1;
    /** 重要优先级 */
    private static final int PRIORITY_IMPORTANT = 2;
    /** 紧急优先级 */
    private static final int PRIORITY_URGENT = 3;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static String toJson(Object obj) {
        try { return MAPPER.writeValueAsString(obj); }
        catch (Exception e) { throw new RuntimeException("JSON序列化失败", e); }
    }

    @Autowired
    private ImAnnouncementMapper announcementMapper;

    @Autowired
    private ImAnnouncementReadMapper announcementReadMapper;

    @Autowired
    private ImAnnouncementLikeMapper announcementLikeMapper;

    @Autowired
    private ImAnnouncementCommentMapper announcementCommentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAnnouncement(ImAnnouncementCreateRequest request, Long userId) {
        ImAnnouncement announcement = new ImAnnouncement();
        BeanUtils.copyProperties(request, announcement);

        announcement.setStatus(STATUS_DRAFT);
        // 必须落创建人：撤回/删除/置顶都靠 publisher_id 判权，原先只在发布时才写入，
        // 草稿阶段 publisher_id 为 NULL，导致删除/撤回直接 NPE，任何人都能改别人的草稿。
        announcement.setPublisherId(userId);
        announcement.setViewCount(0);
        announcement.setLikeCount(0);
        announcement.setCommentCount(0);
        announcement.setReadCount(0);
        announcement.setCreateTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());

        // 处理附件
        if (request.getAttachments() != null && !request.getAttachments().isEmpty()) {
            announcement.setAttachments(toJson(request.getAttachments()));
        }

        // 处理目标ID列表
        if (request.getTargetIds() != null && !request.getTargetIds().isEmpty()) {
            announcement.setTargetIds(toJson(request.getTargetIds()));
            announcement.setTotalTargetCount(request.getTargetIds().size());
        } else {
            announcement.setTotalTargetCount(0); // 全员公告需要后续计算
        }

        announcementMapper.insert(announcement);
        log.info("创建公告成功: announcementId={}, title={}, publisher={}", announcement.getId(), announcement.getTitle(), userId);
        return announcement.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAnnouncement(ImAnnouncementUpdateRequest request, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(request.getId());
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有草稿或已撤回的公告才能修改
        if (!STATUS_DRAFT.equals(announcement.getStatus()) && !STATUS_WITHDRAWN.equals(announcement.getStatus())) {
            BusinessExceptionHelper.throwNotAllowed("只能修改草稿或已撤回的公告");
        }

        // 只有创建人能改自己的草稿（publisher_id 为空的历史数据放行，避免存量全部锁死）
        if (announcement.getPublisherId() != null && !announcement.getPublisherId().equals(userId)) {
            BusinessExceptionHelper.throwNotAllowed("只能修改自己创建的公告");
        }

        if (request.getTitle() != null) {
            announcement.setTitle(request.getTitle());
        }
        if (request.getContent() != null) {
            announcement.setContent(request.getContent());
        }
        if (request.getPriority() != null) {
            announcement.setPriority(request.getPriority());
        }
        if (request.getExpiryTime() != null) {
            announcement.setExpiryTime(request.getExpiryTime());
        }
        if (request.getIsPinned() != null) {
            announcement.setIsPinned(request.getIsPinned());
        }
        if (request.getAllowComment() != null) {
            announcement.setAllowComment(request.getAllowComment());
        }
        if (request.getRemark() != null) {
            announcement.setRemark(request.getRemark());
        }

        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
        log.info("更新公告成功: announcementId={}, operator={}", request.getId(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnouncement(Long announcementId, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 只有发布人可以删除（用 userId.equals 兜 publisher_id 为空的老数据，避免 NPE）
        if (!userId.equals(announcement.getPublisherId())) {
            BusinessExceptionHelper.throwOnlyPublisherCanDelete();
        }

        announcementMapper.deleteById(announcementId);
        log.info("删除公告成功: announcementId={}, operator={}", announcementId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImAnnouncementDetailVO getAnnouncementDetail(Long announcementId, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 原子递增浏览次数
        announcementMapper.incrementViewCount(announcementId);
        announcement.setViewCount(announcement.getViewCount() + 1);

        // 记录用户已读状态
        ImAnnouncementRead existRead = announcementReadMapper.selectByAnnouncementIdAndUserId(announcementId, userId);
        if (existRead == null) {
            ImAnnouncementRead announcementRead = new ImAnnouncementRead();
            announcementRead.setAnnouncementId(announcementId);
            announcementRead.setUserId(userId);
            announcementRead.setReadTime(LocalDateTime.now());
            announcementReadMapper.insert(announcementRead);

            // 原子递增已读人数
            announcementMapper.incrementReadCount(announcementId);
            announcement.setReadCount(announcement.getReadCount() + 1);
        }

        return convertToDetailVO(announcement, userId);
    }

    @Override
    public IPage<ImAnnouncementVO> getAnnouncementPage(ImAnnouncementQueryRequest request, Long userId) {
        Page<ImAnnouncement> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<ImAnnouncement> announcementPage = announcementMapper.selectAnnouncementPage(page, request);

        // 批量加载用户的点赞和已读状态
        final Set<Long> likedIds = new HashSet<>();
        final Set<Long> readIds = new HashSet<>();
        if (userId != null) {
            List<Long> announcementIds = announcementPage.getRecords().stream()
                    .map(ImAnnouncement::getId).collect(Collectors.toList());
            if (!announcementIds.isEmpty()) {
                List<ImAnnouncementLike> likes = announcementLikeMapper.selectList(
                        new LambdaQueryWrapper<ImAnnouncementLike>()
                                .eq(ImAnnouncementLike::getUserId, userId)
                                .in(ImAnnouncementLike::getAnnouncementId, announcementIds));
                likedIds.addAll(likes.stream().map(ImAnnouncementLike::getAnnouncementId).collect(Collectors.toSet()));

                List<ImAnnouncementRead> reads = announcementReadMapper.selectList(
                        new LambdaQueryWrapper<ImAnnouncementRead>()
                                .eq(ImAnnouncementRead::getUserId, userId)
                                .in(ImAnnouncementRead::getAnnouncementId, announcementIds));
                readIds.addAll(reads.stream().map(ImAnnouncementRead::getAnnouncementId).collect(Collectors.toSet()));
            }
        }

        Page<ImAnnouncementVO> voPage = new Page<>(announcementPage.getCurrent(), announcementPage.getSize(), announcementPage.getTotal());
        List<ImAnnouncementVO> vos = announcementPage.getRecords().stream()
                .map(a -> convertToVO(a, userId, likedIds, readIds))
                .collect(Collectors.toList());
        voPage.setRecords(vos);

        return voPage;
    }

    @Override
    public List<ImAnnouncementVO> getPinnedAnnouncements() {
        List<ImAnnouncement> announcements = announcementMapper.selectPinnedAnnouncements();
        return announcements.stream()
                .map(a -> convertToVO(a, null))
                .collect(Collectors.toList());
    }

    @Override
    public List<ImAnnouncementVO> getLatestAnnouncements(int limit) {
        List<ImAnnouncement> announcements = announcementMapper.selectLatestAnnouncements(limit);
        return announcements.stream()
                .map(a -> convertToVO(a, null))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishAnnouncement(Long announcementId, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        if (!STATUS_DRAFT.equals(announcement.getStatus())) {
            BusinessExceptionHelper.throwNotAllowed("只能发布草稿状态的公告");
        }

        // 不能发布别人创建的草稿（publisher_id 为空的历史数据放行）
        if (announcement.getPublisherId() != null && !announcement.getPublisherId().equals(userId)) {
            BusinessExceptionHelper.throwNotAllowed("只能发布自己创建的公告");
        }

        announcement.setStatus(STATUS_PUBLISHED);
        announcement.setPublisherId(userId);
        announcement.setPublishTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);

        // 发送通知给目标用户
        log.info("发布公告成功: announcementId={}, publisher={}", announcementId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawAnnouncement(Long announcementId, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        if (!userId.equals(announcement.getPublisherId())) {
            BusinessExceptionHelper.throwOnlyPublisherCanWithdraw();
        }

        announcement.setStatus(STATUS_WITHDRAWN);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
        log.info("撤回公告成功: announcementId={}, operator={}", announcementId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long announcementId, Long userId) {
        // 检查是否已读
        ImAnnouncementRead existRead = announcementReadMapper.selectByAnnouncementIdAndUserId(announcementId, userId);
        if (existRead != null) {
            return; // 已读，无需重复处理
        }

        // 记录已读状态
        ImAnnouncementRead announcementRead = new ImAnnouncementRead();
        announcementRead.setAnnouncementId(announcementId);
        announcementRead.setUserId(userId);
        announcementRead.setReadTime(LocalDateTime.now());
        announcementReadMapper.insert(announcementRead);

        // 原子递增已读人数
        announcementMapper.incrementReadCount(announcementId);
        log.info("标记公告已读: announcementId={}, userId={}", announcementId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllAsRead(Long userId) {
        // 查询所有已发布的公告
        LambdaQueryWrapper<ImAnnouncement> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ImAnnouncement::getStatus, STATUS_PUBLISHED);
        List<ImAnnouncement> announcements = announcementMapper.selectList(queryWrapper);

        // 筛选未读公告
        List<Long> readAnnouncementIds = announcementReadMapper.selectReadAnnouncementIdsByUserId(userId);
        Set<Long> readSet = new HashSet<>(readAnnouncementIds);
        List<ImAnnouncement> unreadAnnouncements = announcements.stream()
                .filter(a -> !readSet.contains(a.getId()))
                .collect(Collectors.toList());

        if (!unreadAnnouncements.isEmpty()) {
            // 批量插入已读记录（1次INSERT替代N次）
            LocalDateTime now = LocalDateTime.now();
            List<ImAnnouncementRead> readRecords = unreadAnnouncements.stream().map(a -> {
                ImAnnouncementRead read = new ImAnnouncementRead();
                read.setAnnouncementId(a.getId());
                read.setUserId(userId);
                read.setReadTime(now);
                return read;
            }).collect(Collectors.toList());
            announcementReadMapper.batchInsert(readRecords);

            // 逐个递增已读人数（需要原子SQL）
            for (ImAnnouncement announcement : unreadAnnouncements) {
                announcementMapper.incrementReadCount(announcement.getId());
            }
        }
        log.info("标记所有公告已读: userId={}, count={}", userId, unreadAnnouncements.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleLike(Long announcementId, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 检查是否已点赞
        ImAnnouncementLike existLike = announcementLikeMapper.selectByAnnouncementIdAndUserId(announcementId, userId);
        if (existLike != null) {
            // 已点赞，取消点赞
            announcementLikeMapper.deleteById(existLike.getId());
            announcement.setLikeCount(Math.max(0, announcement.getLikeCount() - 1));
            announcementMapper.updateById(announcement);
            log.info("取消点赞公告: announcementId={}, userId={}", announcementId, userId);
        } else {
            // 未点赞，添加点赞
            ImAnnouncementLike announcementLike = new ImAnnouncementLike();
            announcementLike.setAnnouncementId(announcementId);
            announcementLike.setUserId(userId);
            announcementLike.setLikeTime(LocalDateTime.now());
            announcementLikeMapper.insert(announcementLike);

            announcement.setLikeCount(announcement.getLikeCount() + 1);
            announcementMapper.updateById(announcement);
            log.info("点赞公告: announcementId={}, userId={}", announcementId, userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addComment(Long announcementId, String content, Long userId) {
        // 检查公告是否存在
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 检查是否允许评论
        if (announcement.getAllowComment() != null && !announcement.getAllowComment()) {
            BusinessExceptionHelper.throwAnnouncementNoComment();
        }

        // 创建评论
        ImAnnouncementComment comment = new ImAnnouncementComment();
        comment.setAnnouncementId(announcementId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(ROOT_PARENT_ID); // 一级评论
        comment.setCreateTime(LocalDateTime.now());
        comment.setIsDeleted(NOT_DELETED);
        announcementCommentMapper.insert(comment);

        // 更新公告的评论数
        announcement.setCommentCount(announcement.getCommentCount() + 1);
        announcementMapper.updateById(announcement);

        log.info("添加公告评论: announcementId={}, contentLength={}, userId={}", announcementId, content != null ? content.length() : 0, userId);
        return comment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long userId) {
        // 查询评论
        ImAnnouncementComment comment = announcementCommentMapper.selectById(commentId);
        if (comment == null) {
            BusinessExceptionHelper.throwCommentNotFound();
        }

        // 只有评论作者或公告发布人可以删除评论
        ImAnnouncement announcement = announcementMapper.selectById(comment.getAnnouncementId());
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        if (!comment.getUserId().equals(userId) && !announcement.getPublisherId().equals(userId)) {
            BusinessExceptionHelper.throwOnlyCommentAuthorOrPublisherCanDelete();
        }

        // 软删除评论
        comment.setIsDeleted(DELETED);
        announcementCommentMapper.updateById(comment);

        // 更新公告的评论数
        announcement.setCommentCount(Math.max(0, announcement.getCommentCount() - 1));
        announcementMapper.updateById(announcement);

        log.info("删除公告评论: commentId={}, userId={}", commentId, userId);
    }

    @Override
    public Map<String, Object> getAnnouncementStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 总发布数
        int totalPublished = announcementMapper.countByPublisherId(userId);
        stats.put("totalPublished", totalPublished);

        // 草稿数
        Long draftCount = announcementMapper.selectCount(
                new LambdaQueryWrapper<ImAnnouncement>()
                        .eq(ImAnnouncement::getPublisherId, userId)
                        .eq(ImAnnouncement::getStatus, STATUS_DRAFT)
        );
        stats.put("draftCount", draftCount != null ? draftCount : 0);

        // 已发布数
        Long publishedCount = announcementMapper.selectCount(
                new LambdaQueryWrapper<ImAnnouncement>()
                        .eq(ImAnnouncement::getPublisherId, userId)
                        .eq(ImAnnouncement::getStatus, STATUS_PUBLISHED)
        );
        stats.put("publishedCount", publishedCount != null ? publishedCount : 0);

        return stats;
    }

    @Override
    public List<Map<String, Object>> getReadUsers(Long announcementId) {
        List<ImAnnouncementRead> readRecords = announcementReadMapper.selectByAnnouncementId(announcementId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ImAnnouncementRead record : readRecords) {
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("userId", record.getUserId());
            userMap.put("userNickname", record.getUserNickname());
            userMap.put("userAvatar", record.getUserAvatar());
            userMap.put("readTime", record.getReadTime());
            result.add(userMap);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getLikedUsers(Long announcementId) {
        List<ImAnnouncementLike> likeRecords = announcementLikeMapper.selectByAnnouncementId(announcementId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ImAnnouncementLike record : likeRecords) {
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("userId", record.getUserId());
            userMap.put("userNickname", record.getUserNickname());
            userMap.put("userAvatar", record.getUserAvatar());
            userMap.put("likeTime", record.getLikeTime());
            result.add(userMap);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setPinned(Long announcementId, Boolean pinned, Long userId) {
        ImAnnouncement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            BusinessExceptionHelper.throwAnnouncementNotFound();
        }

        // 置顶属于发布行为，仅创建人可改（原先无任何校验，任何登录用户都能置顶别人的公告）
        if (!userId.equals(announcement.getPublisherId())) {
            BusinessExceptionHelper.throwNotAllowed("只有公告创建人可以设置置顶");
        }

        announcement.setIsPinned(pinned);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
        log.info("设置公告置顶状态: announcementId={}, pinned={}, operator={}", announcementId, pinned, userId);
    }

    /**
     * 转换为VO
     */
    private ImAnnouncementVO convertToVO(ImAnnouncement announcement, Long userId) {
        return convertToVO(announcement, userId, null, null);
    }

    private ImAnnouncementVO convertToVO(ImAnnouncement announcement, Long userId,
                                          Set<Long> preloadedLikedIds, Set<Long> preloadedReadIds) {
        ImAnnouncementVO vo = new ImAnnouncementVO();
        BeanUtils.copyProperties(announcement, vo);

        vo.setAnnouncementTypeDisplay(getTypeDisplay(announcement.getAnnouncementType()));
        vo.setPriorityDisplay(getPriorityDisplay(announcement.getPriority()));
        vo.setStatusDisplay(getStatusDisplay(announcement.getStatus()));

        if (announcement.getTotalTargetCount() != null && announcement.getTotalTargetCount() > 0) {
            int readPercent = (int) ((announcement.getReadCount() * 100.0) / announcement.getTotalTargetCount());
            vo.setReadPercent(readPercent);
        }

        if (announcement.getExpiryTime() != null) {
            vo.setIsExpired(announcement.getExpiryTime().isBefore(LocalDateTime.now()));
        } else {
            vo.setIsExpired(false);
        }

        if (userId != null) {
            if (preloadedLikedIds != null) {
                vo.setIsLiked(preloadedLikedIds.contains(announcement.getId()));
            } else {
                ImAnnouncementLike likeRecord = announcementLikeMapper.selectByAnnouncementIdAndUserId(announcement.getId(), userId);
                vo.setIsLiked(likeRecord != null);
            }
            if (preloadedReadIds != null) {
                vo.setIsRead(preloadedReadIds.contains(announcement.getId()));
            } else {
                ImAnnouncementRead readRecord = announcementReadMapper.selectByAnnouncementIdAndUserId(announcement.getId(), userId);
                vo.setIsRead(readRecord != null);
            }
        } else {
            vo.setIsLiked(false);
            vo.setIsRead(false);
        }

        return vo;
    }

    /**
     * 转换为详情VO
     */
    private ImAnnouncementDetailVO convertToDetailVO(ImAnnouncement announcement, Long userId) {
        ImAnnouncementDetailVO vo = new ImAnnouncementDetailVO();
        BeanUtils.copyProperties(announcement, vo);

        // 设置显示名称
        vo.setAnnouncementTypeDisplay(getTypeDisplay(announcement.getAnnouncementType()));
        vo.setPriorityDisplay(getPriorityDisplay(announcement.getPriority()));
        vo.setStatusDisplay(getStatusDisplay(announcement.getStatus()));
        vo.setTargetTypeDisplay(getTargetTypeDisplay(announcement.getTargetType()));

        // 解析附件
        if (announcement.getAttachments() != null && !announcement.getAttachments().isEmpty()) {
            try {
                List<ImAnnouncementCreateRequest.AttachmentInfo> attachments =
                        MAPPER.readValue(announcement.getAttachments(),
                                MAPPER.getTypeFactory().constructCollectionType(List.class, ImAnnouncementCreateRequest.AttachmentInfo.class));
                // 转换为详情VO的附件格式
            } catch (Exception e) {
                log.warn("解析附件失败: announcementId={}", announcement.getId(), e);
            }
        }

        // 计算阅读进度百分比
        if (announcement.getTotalTargetCount() != null && announcement.getTotalTargetCount() > 0) {
            int readPercent = (int) ((announcement.getReadCount() * 100.0) / announcement.getTotalTargetCount());
            vo.setReadPercent(readPercent);
        }

        // 判断是否过期
        if (announcement.getExpiryTime() != null) {
            vo.setIsExpired(announcement.getExpiryTime().isBefore(LocalDateTime.now()));
        } else {
            vo.setIsExpired(false);
        }

        // 设置评论列表、已读用户列表、点赞用户列表
        // 获取评论列表
        List<ImAnnouncementComment> comments = announcementCommentMapper.selectByAnnouncementId(announcement.getId());
        List<com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.AnnouncementComment> commentList = new ArrayList<>();
        for (ImAnnouncementComment comment : comments) {
            com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.AnnouncementComment commentVO =
                new com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.AnnouncementComment();
            commentVO.setId(comment.getId());
            commentVO.setContent(comment.getContent());
            commentVO.setCommentatorId(comment.getUserId());
            commentVO.setCommentatorName(comment.getUserNickname());
            commentVO.setCommentatorAvatar(comment.getUserAvatar());
            commentVO.setCommentTime(comment.getCreateTime());
            commentList.add(commentVO);
        }
        vo.setComments(commentList);

        // 获取已读用户列表（限制前100个）
        List<ImAnnouncementRead> readRecords = announcementReadMapper.selectByAnnouncementId(announcement.getId());
        List<com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.ReadUser> readUserList = new ArrayList<>();
        for (ImAnnouncementRead record : readRecords) {
            com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.ReadUser readUser =
                new com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.ReadUser();
            readUser.setUserId(record.getUserId());
            readUser.setUserName(record.getUserNickname());
            readUser.setUserAvatar(record.getUserAvatar());
            readUser.setReadTime(record.getReadTime());
            readUserList.add(readUser);
        }
        vo.setReadUsers(readUserList);

        // 获取点赞用户列表（限制前100个）
        List<ImAnnouncementLike> likeRecords = announcementLikeMapper.selectByAnnouncementId(announcement.getId());
        List<com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.LikedUser> likedUserList = new ArrayList<>();
        for (ImAnnouncementLike record : likeRecords) {
            com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.LikedUser likedUser =
                new com.itxinfei.xfim.im.vo.announcement.ImAnnouncementDetailVO.LikedUser();
            likedUser.setUserId(record.getUserId());
            likedUser.setUserName(record.getUserNickname());
            likedUser.setUserAvatar(record.getUserAvatar());
            likedUser.setLikeTime(record.getLikeTime());
            likedUserList.add(likedUser);
        }
        vo.setLikedUsers(likedUserList);

        return vo;
    }

    private String getTypeDisplay(String type) {
        if (type == null) { return "系统公告"; }
        switch (type) {
            case TYPE_SYSTEM: return "系统公告";
            case TYPE_DEPARTMENT: return "部门公告";
            case TYPE_PROJECT: return "项目公告";
            default: return type;
        }
    }

    private String getPriorityDisplay(Integer priority) {
        if (priority == null) { return "普通"; }
        switch (priority) {
            case PRIORITY_NORMAL: return "普通";
            case PRIORITY_IMPORTANT: return "重要";
            case PRIORITY_URGENT: return "紧急";
            default: return "普通";
        }
    }

    private String getStatusDisplay(String status) {
        if (status == null) { return "草稿"; }
        switch (status) {
            case STATUS_DRAFT: return "草稿";
            case STATUS_PUBLISHED: return "已发布";
            case STATUS_EXPIRED: return "已过期";
            case STATUS_WITHDRAWN: return "已撤回";
            default: return status;
        }
    }

    private String getTargetTypeDisplay(String targetType) {
        if (targetType == null) { return "全部"; }
        switch (targetType) {
            case TARGET_TYPE_ALL: return "全部";
            case TYPE_DEPARTMENT: return "指定部门";
            case TARGET_TYPE_ROLE: return "指定角色";
            case TARGET_TYPE_USER: return "指定用户";
            default: return targetType;
        }
    }
}
