package com.itxinfei.xfim.im.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.domain.ImWorkReport;
import com.itxinfei.xfim.im.domain.ImWorkReportComment;
import com.itxinfei.xfim.im.domain.ImWorkReportLike;
import com.itxinfei.xfim.im.dto.workreport.WorkReportCreateRequest;
import com.itxinfei.xfim.im.dto.workreport.WorkReportQueryRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.mapper.ImWorkReportCommentMapper;
import com.itxinfei.xfim.im.mapper.ImWorkReportLikeMapper;
import com.itxinfei.xfim.im.mapper.ImWorkReportMapper;
import com.itxinfei.xfim.im.service.ImWorkReportService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.vo.workreport.WorkReportCommentVO;
import com.itxinfei.xfim.im.vo.workreport.WorkReportDetailVO;
import com.itxinfei.xfim.im.vo.workreport.WorkReportLikeUserVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工作日志服务实现
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImWorkReportServiceImpl implements ImWorkReportService {

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_SUBMITTED = "SUBMITTED";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String REPORT_TYPE_DAILY = "DAILY";
    private static final String REPORT_TYPE_WEEKLY = "WEEKLY";
    private static final String REPORT_TYPE_MONTHLY = "MONTHLY";
    private static final String COMPLETION_STATUS_PENDING = "PENDING";
    private static final String VISIBILITY_PRIVATE = "PRIVATE";
    private static final String VISIBILITY_DEPARTMENT = "DEPARTMENT";
    private static final String VISIBILITY_PUBLIC = "PUBLIC";

    @Autowired
    private ImWorkReportMapper workReportMapper;

    @Autowired
    private ImWorkReportCommentMapper commentMapper;

    @Autowired
    private ImWorkReportLikeMapper likeMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createReport(WorkReportCreateRequest request, Long userId) {
        ImWorkReport report = new ImWorkReport();
        BeanUtils.copyProperties(request, report);
        report.setUserId(userId);
        report.setStatus(Boolean.TRUE.equals(request.getIsDraft()) ? STATUS_DRAFT : STATUS_SUBMITTED);
        report.setSubmitTime(LocalDateTime.now());
        workReportMapper.insert(report);
        return report.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateReport(Long reportId, WorkReportCreateRequest request, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }
        if (!report.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }
        if (STATUS_SUBMITTED.equals(report.getStatus())) {
            BusinessExceptionHelper.throwCannotModifySubmitted();
        }

        BeanUtils.copyProperties(request, report);
        workReportMapper.updateById(report);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteReport(Long reportId, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }
        if (!report.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }
        if (STATUS_SUBMITTED.equals(report.getStatus())) {
            BusinessExceptionHelper.throwCannotDeleteSubmitted();
        }
        workReportMapper.deleteById(reportId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReport(Long reportId, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }
        if (!report.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }
        report.setStatus(STATUS_SUBMITTED);
        report.setSubmitTime(LocalDateTime.now());
        workReportMapper.updateById(report);
    }

    @Override
    public WorkReportDetailVO getReportDetail(Long reportId, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }

        WorkReportDetailVO vo = new WorkReportDetailVO();
        BeanUtils.copyProperties(report, vo);

        // 获取用户信息
        SysUser user = userMapper.selectImUserById(report.getUserId());
        if (user != null) {
            vo.setUserName(user.getNickName());
            vo.setUserAvatar(user.getAvatar());
        }

        // 获取审批人信息
        if (report.getApproverId() != null) {
            SysUser approver = userMapper.selectImUserById(report.getApproverId());
            if (approver != null) {
                vo.setApproverName(approver.getNickName());
            }
        }

        // 获取评论列表
        List<ImWorkReportComment> comments = commentMapper.selectByReportId(reportId);
        vo.setCommentCount(comments.size());
        vo.setComments(convertToCommentVOList(comments));

        // 获取点赞列表
        List<ImWorkReportLike> likes = likeMapper.selectByReportId(reportId);
        vo.setLikeCount(likes.size());

        // 检查是否已点赞
        ImWorkReportLike myLike = likeMapper.selectByReportAndUser(reportId, userId);
        vo.setIsLiked(myLike != null);

        // 批量加载点赞用户信息
        List<Long> likeUserIds = likes.stream().map(ImWorkReportLike::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> likeUserMap = new HashMap<>();
        if (!likeUserIds.isEmpty()) {
            List<SysUser> likeUsers = userMapper.selectImUserListByIds(likeUserIds);
            for (SysUser u : likeUsers) {
                likeUserMap.put(u.getUserId(), u);
            }
        }
        List<WorkReportLikeUserVO> likeUserVOs = likes.stream().map(like -> {
            WorkReportLikeUserVO likeUserVO = new WorkReportLikeUserVO();
            likeUserVO.setUserId(like.getUserId());
            SysUser likeUser = likeUserMap.get(like.getUserId());
            if (likeUser != null) {
                likeUserVO.setUserName(likeUser.getNickName());
                likeUserVO.setUserAvatar(likeUser.getAvatar());
            }
            return likeUserVO;
        }).collect(Collectors.toList());
        vo.setLikeUsers(likeUserVOs);

        // 设置附件列表
        if (StrUtil.isNotBlank(report.getAttachments())) {
            vo.setAttachmentList(Arrays.asList(report.getAttachments().split(",")));
        }

        // 设置类型名称
        vo.setReportTypeName(getReportTypeName(report.getReportType()));
        vo.setCompletionStatusName(getCompletionStatusName(report.getCompletionStatus()));
        vo.setVisibilityName(getVisibilityName(report.getVisibility()));
        vo.setStatusName(getStatusName(report.getStatus()));

        return vo;
    }

    @Override
    public IPage<WorkReportDetailVO> getReportPage(WorkReportQueryRequest request, Long userId) {
        Page<ImWorkReport> page = new Page<>(request.getPageNum(), request.getPageSize());
        IPage<ImWorkReport> reportPage = workReportMapper.selectReportPage(page, request);

        Page<WorkReportDetailVO> resultPage = new Page<>(reportPage.getCurrent(), reportPage.getSize(), reportPage.getTotal());
        List<WorkReportDetailVO> voList = batchConvertToDetailVO(reportPage.getRecords());
        resultPage.setRecords(voList);

        return resultPage;
    }

    @Override
    public List<WorkReportDetailVO> getMyReports(Long userId) {
        List<ImWorkReport> reports = workReportMapper.selectByUserId(userId);
        return batchConvertToDetailVO(reports);
    }

    /**
     * 批量转换报告VO，预加载用户信息和计数，避免N+1
     */
    private List<WorkReportDetailVO> batchConvertToDetailVO(List<ImWorkReport> reports) {
        if (CollUtil.isEmpty(reports)) {
            return new ArrayList<>();
        }

        // 批量加载用户信息
        List<Long> userIds = reports.stream().map(ImWorkReport::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = userMapper.selectImUserListByIds(userIds);
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        // 批量加载评论数和点赞数
        List<Long> reportIds = reports.stream().map(ImWorkReport::getId).collect(Collectors.toList());
        Map<Long, Integer> commentCountMap = new HashMap<>();
        Map<Long, Integer> likeCountMap = new HashMap<>();
        for (Long reportId : reportIds) {
            commentCountMap.put(reportId, commentMapper.countByReportId(reportId));
            likeCountMap.put(reportId, likeMapper.countByReportId(reportId));
        }

        return reports.stream().map(report -> {
            WorkReportDetailVO vo = new WorkReportDetailVO();
            BeanUtils.copyProperties(report, vo);

            SysUser user = userMap.get(report.getUserId());
            if (user != null) {
                vo.setUserName(user.getNickName());
                vo.setUserAvatar(user.getAvatar());
            }

            vo.setCommentCount(commentCountMap.getOrDefault(report.getId(), 0));
            vo.setLikeCount(likeCountMap.getOrDefault(report.getId(), 0));

            if (StrUtil.isNotBlank(report.getAttachments())) {
                vo.setAttachmentList(Arrays.asList(report.getAttachments().split(",")));
            }

            vo.setReportTypeName(getReportTypeName(report.getReportType()));
            vo.setCompletionStatusName(getCompletionStatusName(report.getCompletionStatus()));
            vo.setVisibilityName(getVisibilityName(report.getVisibility()));
            vo.setStatusName(getStatusName(report.getStatus()));

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addComment(Long reportId, String content, Long parentId, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }

        ImWorkReportComment comment = new ImWorkReportComment();
        comment.setReportId(reportId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setCreateTime(LocalDateTime.now());
        commentMapper.insert(comment);
        return comment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long userId) {
        ImWorkReportComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            BusinessExceptionHelper.throwCommentNotFound();
        }
        if (!comment.getUserId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }
        commentMapper.deleteById(commentId);
    }

    @Override
    public List<WorkReportCommentVO> getComments(Long reportId) {
        List<ImWorkReportComment> comments = commentMapper.selectByReportId(reportId);
        return convertToCommentVOList(comments);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long reportId, Long userId) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }

        ImWorkReportLike existingLike = likeMapper.selectByReportAndUser(reportId, userId);
        if (existingLike != null) {
            // 取消点赞
            likeMapper.deleteById(existingLike.getId());
            return false;
        } else {
            // 添加点赞
            ImWorkReportLike like = new ImWorkReportLike();
            like.setReportId(reportId);
            like.setUserId(userId);
            like.setCreateTime(LocalDateTime.now());
            likeMapper.insert(like);
            return true;
        }
    }

    @Override
    public List<WorkReportLikeUserVO> getLikeUsers(Long reportId) {
        List<ImWorkReportLike> likes = likeMapper.selectByReportId(reportId);
        if (likes.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量加载用户信息
        List<Long> userIds = likes.stream().map(ImWorkReportLike::getUserId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = userMapper.selectImUserListByIds(userIds);
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        return likes.stream().map(like -> {
            WorkReportLikeUserVO vo = new WorkReportLikeUserVO();
            vo.setUserId(like.getUserId());
            SysUser user = userMap.get(like.getUserId());
            if (user != null) {
                vo.setUserName(user.getNickName());
                vo.setUserAvatar(user.getAvatar());
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveReport(Long reportId, Long userId, Boolean approved, String remark) {
        ImWorkReport report = workReportMapper.selectById(reportId);
        if (report == null) {
            BusinessExceptionHelper.throwWorkReportNotFound();
        }
        if (!STATUS_SUBMITTED.equals(report.getStatus())) {
            BusinessExceptionHelper.throwOnlySubmittedCanApprove();
        }

        report.setApproverId(userId);
        report.setApproveTime(LocalDateTime.now());
        report.setApproveRemark(remark);
        report.setStatus(approved ? STATUS_APPROVED : STATUS_REJECTED);
        workReportMapper.updateById(report);
    }

    @Override
    public Object getStatistics(Long userId) {
        Integer totalCount = workReportMapper.countByUserId(userId);
        List<ImWorkReport> reports = workReportMapper.selectByUserId(userId);

        int dailyCount = (int) reports.stream().filter(r -> REPORT_TYPE_DAILY.equals(r.getReportType())).count();
        int weeklyCount = (int) reports.stream().filter(r -> REPORT_TYPE_WEEKLY.equals(r.getReportType())).count();
        int monthlyCount = (int) reports.stream().filter(r -> REPORT_TYPE_MONTHLY.equals(r.getReportType())).count();
        int submittedCount = (int) reports.stream().filter(r -> STATUS_SUBMITTED.equals(r.getStatus())).count();
        int draftCount = (int) reports.stream().filter(r -> STATUS_DRAFT.equals(r.getStatus())).count();
        int approvedCount = (int) reports.stream().filter(r -> STATUS_APPROVED.equals(r.getStatus())).count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCount", totalCount);
        stats.put("dailyCount", dailyCount);
        stats.put("weeklyCount", weeklyCount);
        stats.put("monthlyCount", monthlyCount);
        stats.put("submittedCount", submittedCount);
        stats.put("draftCount", draftCount);
        stats.put("approvedCount", approvedCount);

        return stats;
    }

    /**
     * 转换为详情VO
     */
    private WorkReportDetailVO convertToDetailVO(ImWorkReport report) {
        WorkReportDetailVO vo = new WorkReportDetailVO();
        BeanUtils.copyProperties(report, vo);

        SysUser user = userMapper.selectImUserById(report.getUserId());
        if (user != null) {
            vo.setUserName(user.getNickName());
            vo.setUserAvatar(user.getAvatar());
        }

        vo.setCommentCount(commentMapper.countByReportId(report.getId()));
        vo.setLikeCount(likeMapper.countByReportId(report.getId()));

        if (StrUtil.isNotBlank(report.getAttachments())) {
            vo.setAttachmentList(Arrays.asList(report.getAttachments().split(",")));
        }

        vo.setReportTypeName(getReportTypeName(report.getReportType()));
        vo.setCompletionStatusName(getCompletionStatusName(report.getCompletionStatus()));
        vo.setVisibilityName(getVisibilityName(report.getVisibility()));
        vo.setStatusName(getStatusName(report.getStatus()));

        return vo;
    }

    /**
     * 转换评论列表
     */
    private List<WorkReportCommentVO> convertToCommentVOList(List<ImWorkReportComment> comments) {
        if (CollUtil.isEmpty(comments)) {
            return new ArrayList<>();
        }

        // 批量加载父评论
        List<Long> parentIds = comments.stream()
                .map(ImWorkReportComment::getParentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, ImWorkReportComment> parentMap = new HashMap<>();
        if (!parentIds.isEmpty()) {
            List<ImWorkReportComment> parents = commentMapper.selectBatchIds(parentIds);
            for (ImWorkReportComment parent : parents) {
                parentMap.put(parent.getId(), parent);
            }
        }

        return comments.stream().map(comment -> {
            WorkReportCommentVO vo = new WorkReportCommentVO();
            BeanUtils.copyProperties(comment, vo);
            vo.setUserName(comment.getUserName());
            vo.setUserAvatar(comment.getUserAvatar());

            if (comment.getParentId() != null) {
                ImWorkReportComment parent = parentMap.get(comment.getParentId());
                if (parent != null) {
                    vo.setParentContent(parent.getContent());
                }
            }

            return vo;
        }).collect(Collectors.toList());
    }

    private String getReportTypeName(String type) {
        if (REPORT_TYPE_DAILY.equals(type)) {
            return "日报";
        } else if (REPORT_TYPE_WEEKLY.equals(type)) {
            return "周报";
        } else if (REPORT_TYPE_MONTHLY.equals(type)) {
            return "月报";
        }
        return type;
    }

    private String getCompletionStatusName(String status) {
        if (SystemConstants.STATUS_COMPLETED.equals(status)) {
            return "已完成";
        } else if (SystemConstants.STATUS_IN_PROGRESS.equals(status)) {
            return "进行中";
        } else if (COMPLETION_STATUS_PENDING.equals(status)) {
            return "待处理";
        }
        return status;
    }

    private String getVisibilityName(String visibility) {
        if (VISIBILITY_PRIVATE.equals(visibility)) {
            return "私有";
        } else if (VISIBILITY_DEPARTMENT.equals(visibility)) {
            return "部门";
        } else if (VISIBILITY_PUBLIC.equals(visibility)) {
            return "公开";
        }
        return visibility;
    }

    private String getStatusName(String status) {
        if (STATUS_DRAFT.equals(status)) {
            return "草稿";
        } else if (STATUS_SUBMITTED.equals(status)) {
            return "已提交";
        } else if (STATUS_APPROVED.equals(status)) {
            return "已审批";
        } else if (STATUS_REJECTED.equals(status)) {
            return "已退回";
        }
        return status;
    }
}
