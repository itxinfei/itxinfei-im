package com.itxinfei.xfim.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.domain.ImDocument;
import com.itxinfei.xfim.im.domain.ImDocumentCollaborator;
import com.itxinfei.xfim.im.domain.ImDocumentOperationLog;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.dto.document.ImDocumentCollaboratorRequest;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImDocumentCollaboratorMapper;
import com.itxinfei.xfim.im.mapper.ImDocumentMapper;
import com.itxinfei.xfim.im.mapper.ImDocumentOperationLogMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImDocumentCollaborationService;
import com.itxinfei.xfim.im.vo.document.ImDocumentCollaboratorVO;
import com.itxinfei.xfim.im.vo.document.ImDocumentOperationLogVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档协作服务实现
 *
 * @author itxinfei
 */
@Service
public class ImDocumentCollaborationServiceImpl implements ImDocumentCollaborationService {

    private static final Logger logger = LoggerFactory.getLogger(ImDocumentCollaborationServiceImpl.class);

    /**
     * 在线超时时间（分钟）
     */
    private static final int ONLINE_TIMEOUT_MINUTES = 5;

    private static final String PERMISSION_EDIT = "EDIT";
    private static final String PERMISSION_VIEW = "VIEW";
    private static final String ONLINE_STATUS_ONLINE = "ONLINE";
    private static final String ONLINE_STATUS_OFFLINE = "OFFLINE";

    @Autowired
    private ImDocumentCollaboratorMapper documentCollaboratorMapper;

    @Autowired
    private ImDocumentOperationLogMapper documentOperationLogMapper;

    @Autowired
    private ImDocumentMapper documentMapper;

    @Autowired
    private ImSysUserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addCollaborators(ImDocumentCollaboratorRequest request, Long userId) {
        // 检查文档是否存在
        ImDocument document = documentMapper.selectById(request.getDocumentId());
        if (document == null) {
            throw new BusinessException("文档不存在");
        }

        // 检查操作权限
        if (!document.getOwnerId().equals(userId)) {
            ImDocumentCollaborator collaborator = documentCollaboratorMapper.selectByDocumentAndUser(
                    request.getDocumentId(), userId);
            if (collaborator == null || !PERMISSION_EDIT.equals(collaborator.getPermission())) {
                throw new BusinessException("无权限添加协作者");
            }
        }

        // 批量加载已存在的协作者
        List<ImDocumentCollaborator> existingCollaborators = documentCollaboratorMapper.selectByDocumentId(request.getDocumentId());
        Map<Long, ImDocumentCollaborator> existingMap = new HashMap<>();
        for (ImDocumentCollaborator ec : existingCollaborators) {
            existingMap.put(ec.getUserId(), ec);
        }

        // 批量加载用户信息
        List<Long> newUserIds = request.getUserIds().stream()
                .filter(id -> !existingMap.containsKey(id))
                .collect(Collectors.toList());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!newUserIds.isEmpty()) {
            List<SysUser> users = userMapper.selectImUserListByIds(newUserIds);
            for (SysUser user : users) {
                userMap.put(user.getUserId(), user);
            }
        }

        // 处理已有协作者的权限更新
        List<ImDocumentCollaborator> toUpdate = new ArrayList<>();
        for (Long targetUserId : request.getUserIds()) {
            ImDocumentCollaborator existCollaborator = existingMap.get(targetUserId);
            if (existCollaborator != null) {
                existCollaborator.setPermission(request.getPermission());
                existCollaborator.setUpdateTime(LocalDateTime.now());
                toUpdate.add(existCollaborator);
            }
        }
        for (ImDocumentCollaborator collaborator : toUpdate) {
            documentCollaboratorMapper.updateById(collaborator);
        }

        // 批量插入新协作者
        List<ImDocumentCollaborator> collaborators = new ArrayList<>();
        for (Long targetUserId : newUserIds) {
            SysUser user = userMap.get(targetUserId);
            if (user == null) {
                continue;
            }

            ImDocumentCollaborator collaborator = new ImDocumentCollaborator();
            collaborator.setDocumentId(request.getDocumentId());
            collaborator.setUserId(targetUserId);
            collaborator.setUserName(user.getNickName());
            collaborator.setUserAvatar(user.getAvatar());
            collaborator.setPermission(request.getPermission());
            collaborator.setInviterId(userId);
            collaborator.setJoinTime(LocalDateTime.now());
            collaborator.setLastActiveTime(LocalDateTime.now());
            collaborator.setOnlineStatus(ONLINE_STATUS_OFFLINE);
            collaborator.setCreateTime(LocalDateTime.now());
            collaborator.setUpdateTime(LocalDateTime.now());
            collaborators.add(collaborator);
        }
        if (!collaborators.isEmpty()) {
            for (ImDocumentCollaborator collaborator : collaborators) {
                documentCollaboratorMapper.insert(collaborator);
            }
        }

        logger.info("添加协作者成功: documentId={}, count={}", request.getDocumentId(), collaborators.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeCollaborator(Long documentId, Long targetUserId, Long userId) {
        // 检查文档是否存在
        ImDocument document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new BusinessException("文档不存在");
        }

        // 检查操作权限
        boolean canRemove = document.getOwnerId().equals(userId);
        if (!canRemove) {
            ImDocumentCollaborator collaborator = documentCollaboratorMapper.selectByDocumentAndUser(
                    documentId, userId);
            if (collaborator != null && PERMISSION_EDIT.equals(collaborator.getPermission())) {
                canRemove = true;
            }
        }

        if (!canRemove) {
            throw new BusinessException("无权限移除协作者");
        }

        documentCollaboratorMapper.delete(
                new LambdaQueryWrapper<ImDocumentCollaborator>()
                        .eq(ImDocumentCollaborator::getDocumentId, documentId)
                        .eq(ImDocumentCollaborator::getUserId, targetUserId)
        );

        logger.info("移除协作者成功: documentId={}, targetUserId={}", documentId, targetUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePermission(Long documentId, Long targetUserId, String permission, Long userId) {
        // 检查文档是否存在
        ImDocument document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new BusinessException("文档不存在");
        }

        // 只有文档所有者可以修改权限
        if (!document.getOwnerId().equals(userId)) {
            throw new BusinessException("只有文档所有者可以修改权限");
        }

        ImDocumentCollaborator collaborator = documentCollaboratorMapper.selectByDocumentAndUser(
                documentId, targetUserId);
        if (collaborator == null) {
            throw new BusinessException("协作者不存在");
        }

        collaborator.setPermission(permission);
        collaborator.setUpdateTime(LocalDateTime.now());
        documentCollaboratorMapper.updateById(collaborator);

        logger.info("更新协作者权限成功: documentId={}, targetUserId={}, permission={}",
                documentId, targetUserId, permission);
    }

    @Override
    public List<ImDocumentCollaboratorVO> getCollaborators(Long documentId) {
        List<ImDocumentCollaborator> collaborators = documentCollaboratorMapper.selectByDocumentId(documentId);

        return collaborators.stream().map(collaborator -> {
            ImDocumentCollaboratorVO vo = new ImDocumentCollaboratorVO();
            BeanUtils.copyProperties(collaborator, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Long> getCollaborativeDocuments(Long userId) {
        return documentCollaboratorMapper.selectCollaborativeDocumentIds(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void joinDocument(Long documentId, Long userId) {
        ImDocumentCollaborator collaborator = documentCollaboratorMapper.selectByDocumentAndUser(
                documentId, userId);

        if (collaborator != null) {
            documentCollaboratorMapper.updateOnlineStatus(documentId, userId,
                    ONLINE_STATUS_ONLINE, LocalDateTime.now());
        } else {
            // 检查是否有访问权限
            ImDocument document = documentMapper.selectById(documentId);
            if (document == null || (!document.getOwnerId().equals(userId))) {
                throw new BusinessException("无权限访问此文档");
            }

            // 创建临时协作者记录
            SysUser user = userMapper.selectImUserById(userId);
            collaborator = new ImDocumentCollaborator();
            collaborator.setDocumentId(documentId);
            collaborator.setUserId(userId);
            collaborator.setUserName(user != null ? user.getNickName() : "");
            collaborator.setUserAvatar(user != null ? user.getAvatar() : "");
            collaborator.setPermission(document.getOwnerId().equals(userId) ? PERMISSION_EDIT : PERMISSION_VIEW);
            collaborator.setOnlineStatus(ONLINE_STATUS_ONLINE);
            collaborator.setJoinTime(LocalDateTime.now());
            collaborator.setLastActiveTime(LocalDateTime.now());
            documentCollaboratorMapper.insert(collaborator);
        }

        logger.info("用户加入文档编辑: documentId={}, userId={}", documentId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void leaveDocument(Long documentId, Long userId) {
        documentCollaboratorMapper.updateOnlineStatus(documentId, userId,
                ONLINE_STATUS_OFFLINE, LocalDateTime.now());

        logger.info("用户离开文档编辑: documentId={}, userId={}", documentId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCursor(Long documentId, Long userId, String position, String selection) {
        documentCollaboratorMapper.updateCursor(documentId, userId, position, selection);
    }

    @Override
    public List<ImDocumentCollaboratorVO> getOnlineEditors(Long documentId) {
        List<ImDocumentCollaborator> collaborators = documentCollaboratorMapper.selectOnlineEditors(
                documentId, ONLINE_TIMEOUT_MINUTES);

        return collaborators.stream().map(collaborator -> {
            ImDocumentCollaboratorVO vo = new ImDocumentCollaboratorVO();
            BeanUtils.copyProperties(collaborator, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void heartbeat(Long documentId, Long userId) {
        documentCollaboratorMapper.updateOnlineStatus(documentId, userId,
                ONLINE_STATUS_ONLINE, LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logOperation(Long documentId, Long userId, String operationType,
                            Integer position, String content, Integer beforeVersion, Integer afterVersion) {
        SysUser user = userMapper.selectImUserById(userId);
        ImDocumentOperationLog log = new ImDocumentOperationLog();
        log.setDocumentId(documentId);
        log.setUserId(userId);
        log.setUserName(user != null ? user.getNickName() : "");
        log.setOperationType(operationType);
        log.setPosition(position);
        log.setContent(content != null && content.length() > 500 ? content.substring(0, 500) : content);
        log.setContentLength(content != null ? content.length() : 0);
        log.setBeforeVersion(beforeVersion);
        log.setAfterVersion(afterVersion);
        log.setOperationTime(LocalDateTime.now());

        // 生成变更摘要
        String summary = generateChangeSummary(operationType, content);
        log.setChangeSummary(summary);

        documentOperationLogMapper.insert(log);
    }

    @Override
    public List<ImDocumentOperationLogVO> getOperationLogs(Long documentId, Integer limit) {
        int queryLimit = limit != null && limit > 0 ? limit : 100;
        List<ImDocumentOperationLog> logs = documentOperationLogMapper.selectByDocumentId(documentId, queryLimit);

        return logs.stream().map(log -> {
            ImDocumentOperationLogVO vo = new ImDocumentOperationLogVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cleanOldLogs(Long documentId, Integer keepDays) {
        LocalDateTime beforeTime = LocalDateTime.now().minusDays(keepDays);
        int deleted = documentOperationLogMapper.deleteOldLogs(beforeTime);
        logger.info("清理过期操作日志: documentId={}, deleted={}", documentId, deleted);
    }

    /**
     * 生成变更摘要
     */
    private String generateChangeSummary(String operationType, String content) {
        switch (operationType) {
            case "INSERT":
                if (content != null && content.length() > 50) {
                    return "插入: " + content.substring(0, 50) + "...";
                }
                return "插入: " + (content != null ? content : "");
            case "DELETE":
                if (content != null && content.length() > 50) {
                    return "删除: " + content.substring(0, 50) + "...";
                }
                return "删除: " + (content != null ? content : "");
            case "UPDATE":
                return "修改内容";
            case "FORMAT":
                return "格式调整";
            default:
                return "其他操作";
        }
    }
}
