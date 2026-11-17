package com.itxinfei.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.im.common.Result;
import com.itxinfei.im.constant.SystemConstants;
import com.itxinfei.im.domain.ImCloudFile;
import com.itxinfei.im.domain.ImCloudFileShare;
import com.itxinfei.im.domain.ImCloudFileVersion;
import com.itxinfei.im.domain.ImCloudFolder;
import com.itxinfei.im.domain.ImFileAsset;
import com.itxinfei.im.domain.ImMessage;
import com.itxinfei.common.core.domain.entity.SysUser;
import com.itxinfei.im.dto.cloud.ImCloudFileMoveRequest;
import com.itxinfei.im.dto.cloud.ImCloudFileShareRequest;
import com.itxinfei.im.dto.cloud.ImCloudFolderCreateRequest;
import cn.hutool.core.collection.CollUtil;
import com.itxinfei.im.exception.BusinessException;
import com.itxinfei.im.mapper.ImCloudFileMapper;
import com.itxinfei.im.mapper.ImCloudFileShareMapper;
import com.itxinfei.im.mapper.ImCloudFileVersionMapper;
import com.itxinfei.im.mapper.ImCloudFolderMapper;
import com.itxinfei.im.mapper.ImFileAssetMapper;
import com.itxinfei.im.mapper.ImMessageMapper;
import com.itxinfei.im.mapper.ImSysUserMapper;
import com.itxinfei.im.service.ImCloudDriveService;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import com.itxinfei.im.util.BusinessExceptionHelper;
import com.itxinfei.im.util.FileUtils;
import com.itxinfei.im.vo.cloud.ImCloudFileShareVO;
import com.itxinfei.im.vo.cloud.ImCloudFileVO;
import com.itxinfei.im.vo.cloud.ImCloudFolderVO;
import com.itxinfei.im.vo.cloud.ImCloudStorageQuotaVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 企业云盘服务实现
 *
 * @author itxinfei
 */
@Service
public class ImCloudDriveServiceImpl implements ImCloudDriveService {

    private static final Logger logger = LoggerFactory.getLogger(ImCloudDriveServiceImpl.class);

    /**
     * 个人存储默认配额 5GB
     */
    private static final long PERSONAL_QUOTA = 5L * 1024 * 1024 * 1024;

    /**
     * 部门存储默认配额 50GB
     */
    private static final long DEPARTMENT_QUOTA = 50L * 1024 * 1024 * 1024;

    /**
     * 公司存储默认配额 500GB
     */
    private static final long COMPANY_QUOTA = 500L * 1024 * 1024 * 1024;

    private static final String ACCESS_PERMISSION_PRIVATE = "PRIVATE";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String SHARE_TYPE_FILE = "FILE";
    private static final String SHARE_STATUS_CANCELLED = "CANCELLED";
    private static final String MESSAGE_TYPE_FILE = "FILE";
    private static final String MESSAGE_TYPE_IMAGE = "IMAGE";
    private static final String DEFAULT_FILE_NAME = "未命名文件";

    private final ImCloudFolderMapper cloudFolderMapper;
    private final ImCloudFileMapper cloudFileMapper;
    private final ImCloudFileShareMapper cloudFileShareMapper;
    private final ImCloudFileVersionMapper cloudFileVersionMapper;
    private final ImFileAssetMapper fileAssetMapper;
    private final ImSysUserMapper userMapper;
    private final ImMessageMapper messageMapper;
    private final com.itxinfei.im.util.MessageEncryptionUtil encryptionUtil;
    private final com.itxinfei.im.util.ImDistributedLock distributedLock;

    @Value("${file.upload.path}")
    private String uploadPath;

    @Value("${file.upload.url-prefix}")
    private String urlPrefix;

    public ImCloudDriveServiceImpl(ImCloudFolderMapper cloudFolderMapper,
                                   ImCloudFileMapper cloudFileMapper,
                                   ImCloudFileShareMapper cloudFileShareMapper,
                                   ImCloudFileVersionMapper cloudFileVersionMapper,
                                   ImFileAssetMapper fileAssetMapper,
                                   ImSysUserMapper userMapper,
                                   ImMessageMapper messageMapper,
                                   com.itxinfei.im.util.MessageEncryptionUtil encryptionUtil,
                                   com.itxinfei.im.util.ImDistributedLock distributedLock) {
        this.cloudFolderMapper = cloudFolderMapper;
        this.cloudFileMapper = cloudFileMapper;
        this.cloudFileShareMapper = cloudFileShareMapper;
        this.cloudFileVersionMapper = cloudFileVersionMapper;
        this.fileAssetMapper = fileAssetMapper;
        this.userMapper = userMapper;
        this.messageMapper = messageMapper;
        this.encryptionUtil = encryptionUtil;
        this.distributedLock = distributedLock;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createFolder(ImCloudFolderCreateRequest request, Long userId) {
        // 检查父文件夹是否存在
        if (request.getParentId() != null && request.getParentId().longValue() != 0) {
            ImCloudFolder parentFolder = cloudFolderMapper.selectById(request.getParentId());
            if (parentFolder == null) {
                BusinessExceptionHelper.throwFolderNotFound();
            }
        }

        // 检查同名文件夹
        ImCloudFolder existFolder = cloudFolderMapper.selectByNameAndOwner(
                request.getParentId(), request.getFolderName(), userId);
        if (existFolder != null) {
            BusinessExceptionHelper.throwFolderNameExists();
        }

        ImCloudFolder folder = new ImCloudFolder();
        folder.setFolderName(request.getFolderName());
        folder.setParentId(request.getParentId());
        folder.setOwnerId(userId);
        folder.setOwnerType(request.getOwnerType());
        folder.setDepartmentId(request.getDepartmentId());
        folder.setAccessPermission(request.getAccessPermission() != null ? request.getAccessPermission() : ACCESS_PERMISSION_PRIVATE);
        folder.setIsDeleted(false);
        folder.setCreateTime(LocalDateTime.now());
        folder.setUpdateTime(LocalDateTime.now());

        // 计算路径和层级
        if (request.getParentId() == 0) {
            folder.setFolderPath("/");
            folder.setLevel(0);
        } else {
            ImCloudFolder parent = cloudFolderMapper.selectById(request.getParentId());
            folder.setFolderPath(parent.getFolderPath() + request.getFolderName() + "/");
            folder.setLevel(parent.getLevel() + 1);
        }

        folder.setSortOrder(0);
        cloudFolderMapper.insert(folder);

        logger.info("创建文件夹成功: folderId={}, userId={}", folder.getId(), userId);
        return folder.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameFolder(Long folderId, String newName, Long userId) {
        ImCloudFolder folder = cloudFolderMapper.selectById(folderId);
        if (folder == null) {
            BusinessExceptionHelper.throwFolderNotFound();
        }

        if (!folder.getOwnerId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权限操作此文件夹");
        }

        folder.setFolderName(newName);
        folder.setUpdateTime(LocalDateTime.now());
        cloudFolderMapper.updateById(folder);

        logger.info("重命名文件夹成功: folderId={}, newName={}", folderId, newName);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFolder(Long folderId, Long userId) {
        ImCloudFolder folder = cloudFolderMapper.selectById(folderId);
        if (folder == null) {
            BusinessExceptionHelper.throwFolderNotFound();
        }

        if (!folder.getOwnerId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }

        folder.setIsDeleted(true);
        folder.setDeleteTime(LocalDateTime.now());
        folder.setUpdateTime(LocalDateTime.now());
        cloudFolderMapper.updateById(folder);

        // 同时删除子文件夹和文件（软删除）
        deleteChildFolders(folderId);
        deleteFilesInFolder(folderId);

        logger.info("删除文件夹成功: folderId={}, userId={}", folderId, userId);
    }

    /**
     * 递归删除子文件夹
     */
    private void deleteChildFolders(Long parentId) {
        List<ImCloudFolder> children = cloudFolderMapper.selectList(
                new LambdaQueryWrapper<ImCloudFolder>()
                        .eq(ImCloudFolder::getParentId, parentId)
                        .eq(ImCloudFolder::getIsDeleted, false)
        );

        for (ImCloudFolder child : children) {
            child.setIsDeleted(true);
            child.setDeleteTime(LocalDateTime.now());
            cloudFolderMapper.updateById(child);
            deleteChildFolders(child.getId());
        }
    }

    /**
     * 删除文件夹内的文件
     */
    private void deleteFilesInFolder(Long folderId) {
        List<ImCloudFile> files = cloudFileMapper.selectList(
                new LambdaQueryWrapper<ImCloudFile>()
                        .eq(ImCloudFile::getFolderId, folderId)
                        .eq(ImCloudFile::getIsDeleted, false)
        );

        for (ImCloudFile file : files) {
            file.setIsDeleted(true);
            file.setDeleteTime(LocalDateTime.now());
            cloudFileMapper.updateById(file);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void permanentlyDeleteFolder(Long folderId, Long userId) {
        ImCloudFolder folder = cloudFolderMapper.selectById(folderId);
        if (folder == null || !folder.getIsDeleted()) {
            BusinessExceptionHelper.throwFolderNotInTrash();
        }

        if (!folder.getOwnerId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }

        // 先递归永久删除子文件夹和文件，避免孤儿记录
        permanentlyDeleteChildFiles(folderId);
        permanentlyDeleteChildFolders(folderId);

        cloudFolderMapper.deleteById(folderId);
        logger.info("永久删除文件夹成功: folderId={}", folderId);
    }

    /**
     * 递归永久删除子文件
     */
    private void permanentlyDeleteChildFiles(Long folderId) {
        List<ImCloudFile> files = cloudFileMapper.selectList(
                new LambdaQueryWrapper<ImCloudFile>()
                        .eq(ImCloudFile::getFolderId, folderId)
                        .eq(ImCloudFile::getIsDeleted, true)
        );
        for (ImCloudFile file : files) {
            cloudFileMapper.deleteById(file.getId());
        }
    }

    /**
     * 递归永久删除子文件夹
     */
    private void permanentlyDeleteChildFolders(Long parentId) {
        List<ImCloudFolder> children = cloudFolderMapper.selectList(
                new LambdaQueryWrapper<ImCloudFolder>()
                        .eq(ImCloudFolder::getParentId, parentId)
                        .eq(ImCloudFolder::getIsDeleted, true)
        );
        for (ImCloudFolder child : children) {
            permanentlyDeleteChildFiles(child.getId());
            permanentlyDeleteChildFolders(child.getId());
            cloudFolderMapper.deleteById(child.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreFolder(Long folderId, Long userId) {
        ImCloudFolder folder = cloudFolderMapper.selectById(folderId);
        if (folder == null) {
            BusinessExceptionHelper.throwFolderNotFound();
        }

        if (!folder.getOwnerId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission();
        }

        folder.setIsDeleted(false);
        folder.setDeleteTime(null);
        folder.setUpdateTime(LocalDateTime.now());
        cloudFolderMapper.updateById(folder);

        // 恢复子文件夹和文件
        restoreChildFolders(folderId);
        restoreFilesInFolder(folderId);

        logger.info("恢复文件夹成功: folderId={}", folderId);
    }

    private void restoreChildFolders(Long parentId) {
        List<ImCloudFolder> children = cloudFolderMapper.selectList(
                new LambdaQueryWrapper<ImCloudFolder>()
                        .eq(ImCloudFolder::getParentId, parentId)
                        .eq(ImCloudFolder::getIsDeleted, true)
        );

        for (ImCloudFolder child : children) {
            child.setIsDeleted(false);
            child.setDeleteTime(null);
            cloudFolderMapper.updateById(child);
            restoreChildFolders(child.getId());
        }
    }

    private void restoreFilesInFolder(Long folderId) {
        List<ImCloudFile> files = cloudFileMapper.selectList(
                new LambdaQueryWrapper<ImCloudFile>()
                        .eq(ImCloudFile::getFolderId, folderId)
                        .eq(ImCloudFile::getIsDeleted, true)
        );

        for (ImCloudFile file : files) {
            file.setIsDeleted(false);
            file.setDeleteTime(null);
            cloudFileMapper.updateById(file);
        }
    }

    @Override
    public List<ImCloudFolderVO> getFolderList(Long parentId, String ownerType, Long userId) {
        List<ImCloudFolder> folders = cloudFolderMapper.selectUserFolders(userId, parentId, ownerType);
        if (CollUtil.isEmpty(folders)) {
            return new ArrayList<>();
        }

        // 批量加载所有者信息
        List<Long> ownerIds = folders.stream().map(ImCloudFolder::getOwnerId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> ownerMap = new HashMap<>();
        if (!ownerIds.isEmpty()) {
            List<SysUser> owners = userMapper.selectImUserListByIds(ownerIds);
            for (SysUser owner : owners) {
                ownerMap.put(owner.getUserId(), owner);
            }
        }

        return folders.stream().map(folder -> {
            ImCloudFolderVO vo = new ImCloudFolderVO();
            BeanUtils.copyProperties(folder, vo);

            SysUser owner = ownerMap.get(folder.getOwnerId());
            if (owner != null) {
                vo.setOwnerName(owner.getNickName());
            }

            vo.setSubFolderCount(cloudFolderMapper.countSubFolders(folder.getId()));
            vo.setFileCount(cloudFolderMapper.countFilesInFolder(folder.getId()));

            vo.setCanEdit(folder.getOwnerId().equals(userId));
            vo.setCanDelete(folder.getOwnerId().equals(userId));

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ImCloudFolderVO> getFolderPath(Long folderId) {
        List<ImCloudFolder> folders = cloudFolderMapper.selectFolderPath(folderId);
        return folders.stream().map(folder -> {
            ImCloudFolderVO vo = new ImCloudFolderVO();
            BeanUtils.copyProperties(folder, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImCloudFileVO uploadFile(Long folderId, MultipartFile file, Long userId) {
                // 检查文件夹是否存在
                if (folderId != 0) {
                    ImCloudFolder folder = cloudFolderMapper.selectById(folderId);
                    if (folder == null) {
                        BusinessExceptionHelper.throwFolderNotFound();
                    }
                }

                // 使用分布式锁保护配额检查+文件写入，防止并发上传超配额
                String lockKey = "cloud:upload:" + userId;
                distributedLock.executeWithLock(lockKey, 30, () -> {
                    Long usedSize = cloudFileMapper.sumUserFileSize(userId);
                    Long totalQuota = PERSONAL_QUOTA;
                    if (usedSize + file.getSize() > totalQuota) {
                        BusinessExceptionHelper.throwStorageInsufficient();
                    }
                    return null;
                });
        
        
        

        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);
        String fileType = FileUtils.getFileType(fileExtension);

        // 保存文件
        String fileName = UUID.randomUUID().toString() + "." + fileExtension;
        String datePath = java.time.LocalDate.now().format(SystemConstants.DATE_FORMAT_SLASH);
        String relativePath = "cloud/" + datePath + "/" + fileName;
        String filePath = uploadPath + relativePath;

        File targetFile = new File(filePath);
        File parentDir = targetFile.getParentFile();
        if (!parentDir.exists()) {
            parentDir.mkdirs();
        }

        try {
            file.transferTo(targetFile);
        } catch (Exception e) {
            logger.error("文件上传失败: {}", e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }

        // 创建文件资产记录
        ImFileAsset fileAsset = new ImFileAsset();
        fileAsset.setFileName(originalFilename);
        fileAsset.setFilePath(relativePath);
        fileAsset.setFileSize(file.getSize());
        fileAsset.setFileType(fileType);
        fileAsset.setFileExt(fileExtension);
        fileAsset.setUploaderId(userId);
        fileAsset.setDownloadCount(0);
        fileAsset.setStatus(STATUS_ACTIVE);
        fileAsset.setCreateTime(LocalDateTime.now());
        fileAssetMapper.insert(fileAsset);

        // 创建云盘文件记录
        ImCloudFile cloudFile = new ImCloudFile();
        cloudFile.setFileAssetId(fileAsset.getId());
        cloudFile.setFolderId(folderId);
        cloudFile.setFileName(originalFilename);
        cloudFile.setFileSize(file.getSize());
        cloudFile.setFileType(fileType);
        cloudFile.setFileExt(fileExtension);
        cloudFile.setMimeType(file.getContentType());
        cloudFile.setUploaderId(userId);
        cloudFile.setDownloadCount(0);
        cloudFile.setPreviewCount(0);
        cloudFile.setAccessPermission(ACCESS_PERMISSION_PRIVATE);
        cloudFile.setIsDeleted(false);
        cloudFile.setCreateTime(LocalDateTime.now());
        cloudFile.setUpdateTime(LocalDateTime.now());
        cloudFileMapper.insert(cloudFile);

        // 获取上传者信息
        SysUser uploader = userMapper.selectImUserById(userId);
        if (uploader != null) {
            cloudFile.setUploaderName(uploader.getNickName());
            cloudFileMapper.updateById(cloudFile);
        }

        logger.info("上传文件成功: fileId={}, userId={}", cloudFile.getId(), userId);
        return convertToVO(cloudFile, userId);
    }

        @Override

        @Transactional(rollbackFor = Exception.class)

        public void renameFile(Long fileId, String newName, Long userId) {

            ImCloudFile cloudFile = cloudFileMapper.selectById(fileId);

            if (cloudFile == null) {

                BusinessExceptionHelper.throwCloudFileNotFound();

            }

    

            if (!cloudFile.getUploaderId().equals(userId)) {

                BusinessExceptionHelper.throwNoPermission("无权限操作此文件");

            }

    

    

    

        cloudFile.setFileName(newName);
        cloudFile.setUpdateTime(LocalDateTime.now());
        cloudFileMapper.updateById(cloudFile);

        logger.info("重命名文件成功: fileId={}, newName={}", fileId, newName);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(Long fileId, Long userId) {
        ImCloudFile cloudFile = cloudFileMapper.selectById(fileId);
        if (cloudFile == null) {
            BusinessExceptionHelper.throwCloudFileNotFound();
        }

        if (!cloudFile.getUploaderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权限操作此文件");
        }

        cloudFile.setIsDeleted(true);
        cloudFile.setDeleteTime(LocalDateTime.now());
        cloudFile.setUpdateTime(LocalDateTime.now());
        cloudFileMapper.updateById(cloudFile);

        logger.info("删除文件成功: fileId={}, userId={}", fileId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void permanentlyDeleteFile(Long fileId, Long userId) {
        ImCloudFile cloudFile = cloudFileMapper.selectById(fileId);
        if (cloudFile == null || !cloudFile.getIsDeleted()) {
            BusinessExceptionHelper.throwCloudFileNotInTrash();
        }

        if (!cloudFile.getUploaderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权限操作此文件");
        }

        // 删除物理文件
        if (cloudFile.getFileAssetId() != null) {
            ImFileAsset fileAsset = fileAssetMapper.selectById(cloudFile.getFileAssetId());
            if (fileAsset != null) {
                // 删除物理文件
                fileAssetMapper.deleteById(fileAsset.getId());
            }
        }

        cloudFileMapper.deleteById(fileId);
        logger.info("永久删除文件成功: fileId={}", fileId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreFile(Long fileId, Long userId) {
        ImCloudFile cloudFile = cloudFileMapper.selectById(fileId);
        if (cloudFile == null) {
            BusinessExceptionHelper.throwCloudFileNotFound();
        }

        if (!cloudFile.getUploaderId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权限操作此文件");
        }

        cloudFile.setIsDeleted(false);
        cloudFile.setDeleteTime(null);
        cloudFile.setUpdateTime(LocalDateTime.now());
        cloudFileMapper.updateById(cloudFile);

        logger.info("恢复文件成功: fileId={}", fileId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveFiles(ImCloudFileMoveRequest request, Long userId) {
        // 检查目标文件夹
        if (request.getTargetFolderId() != 0) {
            ImCloudFolder targetFolder = cloudFolderMapper.selectById(request.getTargetFolderId());
            if (targetFolder == null) {
                BusinessExceptionHelper.throwFolderNotFound();
            }
        }

        // 验证文件归属：只有文件所有者才能移动文件
        for (Long fileId : request.getFileIds()) {
            ImCloudFile file = cloudFileMapper.selectById(fileId);
            if (file == null) {
                BusinessExceptionHelper.throwFileNotFound();
            }
            if (!file.getUploaderId().equals(userId)) {
                BusinessExceptionHelper.throwNoPermission("无权移动该文件");
            }
        }

        cloudFileMapper.batchUpdateFolder(request.getFileIds(), request.getTargetFolderId());
        logger.info("移动文件成功: fileCount={}, targetFolderId={}",
                request.getFileIds().size(), request.getTargetFolderId());
    }

    @Override
    public List<ImCloudFileVO> getFileList(Long folderId, Long userId) {
        List<ImCloudFile> files = cloudFileMapper.selectByFolderId(folderId, userId);
        return batchConvertToVO(files, userId);
    }

    @Override
    public List<ImCloudFileVO> searchFiles(String keyword, String fileType, Long userId) {
        List<ImCloudFile> files = cloudFileMapper.searchFiles(userId, keyword, fileType);
        return batchConvertToVO(files, userId);
    }

    @Override
    public List<ImCloudFileVO> getRecentFiles(Long userId, Integer limit) {
        int queryLimit = limit != null && limit > 0 ? limit : 10;
        List<ImCloudFile> files = cloudFileMapper.selectRecentFiles(userId, queryLimit);
        return batchConvertToVO(files, userId);
    }

    @Override
    public List<ImCloudFileVO> getRecycleBin(Long userId) {
        List<ImCloudFile> files = cloudFileMapper.selectList(
                new LambdaQueryWrapper<ImCloudFile>()
                        .eq(ImCloudFile::getUploaderId, userId)
                        .eq(ImCloudFile::getIsDeleted, true)
                        .orderByDesc(ImCloudFile::getDeleteTime)
        );

        return files.stream().map(f -> convertToVO(f, userId)).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImCloudFileShareVO createShare(ImCloudFileShareRequest request, Long userId) {
        // 生成唯一分享码
        String shareCode = generateShareCode();

        ImCloudFileShare share = new ImCloudFileShare();
        share.setShareType(request.getShareType());
        share.setResourceId(request.getResourceId());
        share.setSharerId(userId);
        share.setShareCode(shareCode);
        share.setShareLink(generateShareLink(shareCode));
        share.setAccessPassword(request.getAccessPassword());
        share.setExpireDays(request.getExpireDays() != null ? request.getExpireDays() : 0);
        share.setAllowDownload(request.getAllowDownload() != null ? request.getAllowDownload() : true);
        share.setAllowPreview(request.getAllowPreview() != null ? request.getAllowPreview() : true);
        share.setViewCount(0);
        share.setDownloadCount(0);
        share.setStatus(STATUS_ACTIVE);
        share.setCreateTime(LocalDateTime.now());
        share.setUpdateTime(LocalDateTime.now());

        // 设置过期时间
        if (request.getExpireDays() != null && request.getExpireDays() > 0) {
            share.setExpireTime(LocalDateTime.now().plusDays(request.getExpireDays()));
        }

        cloudFileShareMapper.insert(share);

        ImCloudFileShareVO vo = new ImCloudFileShareVO();
        BeanUtils.copyProperties(share, vo);
        vo.setHasPassword(share.getAccessPassword() != null && !share.getAccessPassword().isEmpty());

        // 获取分享者信息
        SysUser sharer = userMapper.selectImUserById(userId);
        if (sharer != null) {
            vo.setSharerName(sharer.getNickName());
        }

        // 获取资源名称
        if (SHARE_TYPE_FILE.equals(request.getShareType())) {
            ImCloudFile file = cloudFileMapper.selectById(request.getResourceId());
            if (file != null) {
                vo.setResourceName(file.getFileName());
            }
        } else {
            ImCloudFolder folder = cloudFolderMapper.selectById(request.getResourceId());
            if (folder != null) {
                vo.setResourceName(folder.getFolderName());
            }
        }

        logger.info("创建分享成功: shareId={}, shareCode={}", share.getId(), shareCode);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelShare(Long shareId, Long userId) {
        ImCloudFileShare share = cloudFileShareMapper.selectById(shareId);
        if (share == null) {
            BusinessExceptionHelper.throwShareNotFound();
        }

        if (!share.getSharerId().equals(userId)) {
            BusinessExceptionHelper.throwNoPermission("无权限操作此分享");
        }

        share.setStatus(SHARE_STATUS_CANCELLED);
        share.setUpdateTime(LocalDateTime.now());
        cloudFileShareMapper.updateById(share);

        logger.info("取消分享成功: shareId={}", shareId);
    }

    @Override
    public List<ImCloudFileShareVO> getShareList(Long userId) {
        List<ImCloudFileShare> shares = cloudFileShareMapper.selectBySharerId(userId);

        return shares.stream().map(share -> {
            ImCloudFileShareVO vo = new ImCloudFileShareVO();
            BeanUtils.copyProperties(share, vo);
            vo.setHasPassword(share.getAccessPassword() != null && !share.getAccessPassword().isEmpty());
            vo.setIsExpired(share.getExpireTime() != null && share.getExpireTime().isBefore(LocalDateTime.now()));

            // 获取资源名称
            if (SHARE_TYPE_FILE.equals(share.getShareType())) {
                ImCloudFile file = cloudFileMapper.selectById(share.getResourceId());
                if (file != null) {
                    vo.setResourceName(file.getFileName());
                }
            } else {
                ImCloudFolder folder = cloudFolderMapper.selectById(share.getResourceId());
                if (folder != null) {
                    vo.setResourceName(folder.getFolderName());
                }
            }

            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImCloudFileShareVO accessShare(String shareCode, String accessPassword) {
        ImCloudFileShare share = cloudFileShareMapper.selectByShareCode(shareCode);
        if (share == null) {
            BusinessExceptionHelper.throwShareNotFound();
        }

        if (SHARE_STATUS_CANCELLED.equals(share.getStatus())) {
            BusinessExceptionHelper.throwShareCancelled();
        }

        if (share.getExpireTime() != null && share.getExpireTime().isBefore(LocalDateTime.now())) {
            BusinessExceptionHelper.throwShareExpired();
        }

        // 验证密码
        if (share.getAccessPassword() != null && !share.getAccessPassword().isEmpty()) {
            if (!share.getAccessPassword().equals(accessPassword)) {
                BusinessExceptionHelper.throwPasswordError();
            }
        }

        // 增加访问次数
        cloudFileShareMapper.incrementViewCount(share.getId());

        ImCloudFileShareVO vo = new ImCloudFileShareVO();
        BeanUtils.copyProperties(share, vo);
        vo.setHasPassword(share.getAccessPassword() != null && !share.getAccessPassword().isEmpty());

        return vo;
    }

    @Override
    public ImCloudStorageQuotaVO getStorageQuota(Long userId) {
        ImCloudStorageQuotaVO vo = new ImCloudStorageQuotaVO();

        Long totalCapacity = PERSONAL_QUOTA;
        Long usedCapacity = cloudFileMapper.sumUserFileSize(userId);
        if (usedCapacity == null) {
            usedCapacity = 0L;
        }

        Integer fileCount = cloudFileMapper.countUserFiles(userId);
        Integer folderCount = cloudFolderMapper.selectCount(
                new LambdaQueryWrapper<ImCloudFolder>()
                        .eq(ImCloudFolder::getOwnerId, userId)
                        .eq(ImCloudFolder::getIsDeleted, false)
        ).intValue();

        Long availableCapacity = totalCapacity - usedCapacity;
        Double usageRate = (double) usedCapacity / totalCapacity * 100;

        vo.setTotalCapacity(totalCapacity);
        vo.setUsedCapacity(usedCapacity);
        vo.setAvailableCapacity(availableCapacity);
        vo.setUsageRate(usageRate);
        vo.setFileCount(fileCount != null ? fileCount : 0);
        vo.setFolderCount(folderCount);

        // 格式化显示
        vo.setTotalCapacityFormat(formatFileSize(totalCapacity));
        vo.setUsedCapacityFormat(formatFileSize(usedCapacity));
        vo.setAvailableCapacityFormat(formatFileSize(availableCapacity));

        return vo;
    }

    /**
     * 批量转换文件列表为VO，预加载关联数据避免N+1
     */
    private List<ImCloudFileVO> batchConvertToVO(List<ImCloudFile> cloudFiles, Long currentUserId) {
        if (CollUtil.isEmpty(cloudFiles)) {
            return new ArrayList<>();
        }

        // 批量加载 FileAsset
        List<Long> assetIds = cloudFiles.stream().map(ImCloudFile::getFileAssetId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, ImFileAsset> assetMap = new HashMap<>();
        if (!assetIds.isEmpty()) {
            List<ImFileAsset> assets = fileAssetMapper.selectBatchIds(assetIds);
            for (ImFileAsset asset : assets) {
                assetMap.put(asset.getId(), asset);
            }
        }

        // 批量加载上传者
        List<Long> uploaderIds = cloudFiles.stream().map(ImCloudFile::getUploaderId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> uploaderMap = new HashMap<>();
        if (!uploaderIds.isEmpty()) {
            List<SysUser> uploaders = userMapper.selectImUserListByIds(uploaderIds);
            for (SysUser uploader : uploaders) {
                uploaderMap.put(uploader.getUserId(), uploader);
            }
        }

        return cloudFiles.stream().map(f -> {
            ImCloudFileVO vo = new ImCloudFileVO();
            BeanUtils.copyProperties(f, vo);
            vo.setFileSizeFormat(formatFileSize(f.getFileSize()));

            if (f.getFileAssetId() != null) {
                ImFileAsset asset = assetMap.get(f.getFileAssetId());
                if (asset != null) {
                    vo.setFileUrl(urlPrefix + asset.getFilePath());
                }
            }

            SysUser uploader = uploaderMap.get(f.getUploaderId());
            if (uploader != null) {
                vo.setUploaderName(uploader.getNickName());
                vo.setUploaderAvatar(uploader.getAvatar());
            }

            vo.setCanEdit(f.getUploaderId().equals(currentUserId));
            vo.setCanDelete(f.getUploaderId().equals(currentUserId));
            vo.setCanDownload(true);
            vo.setCanShare(f.getUploaderId().equals(currentUserId));

            ImCloudFileVersion latestVersion = cloudFileVersionMapper.selectLatestVersion(f.getId());
            vo.setLatestVersion(latestVersion != null ? latestVersion.getVersionNumber() : 1);

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 转换为VO
     */
    private ImCloudFileVO convertToVO(ImCloudFile cloudFile, Long currentUserId) {
        ImCloudFileVO vo = new ImCloudFileVO();
        BeanUtils.copyProperties(cloudFile, vo);

        // 格式化文件大小
        vo.setFileSizeFormat(formatFileSize(cloudFile.getFileSize()));

        // 设置文件URL
        if (cloudFile.getFileAssetId() != null) {
            ImFileAsset asset = fileAssetMapper.selectById(cloudFile.getFileAssetId());
            if (asset != null) {
                vo.setFileUrl(urlPrefix + asset.getFilePath());
            }
        }

        // 获取上传者信息
        SysUser uploader = userMapper.selectImUserById(cloudFile.getUploaderId());
        if (uploader != null) {
            vo.setUploaderName(uploader.getNickName());
            vo.setUploaderAvatar(uploader.getAvatar());
        }

        // 权限判断
        vo.setCanEdit(cloudFile.getUploaderId().equals(currentUserId));
        vo.setCanDelete(cloudFile.getUploaderId().equals(currentUserId));
        vo.setCanDownload(true);
        vo.setCanShare(cloudFile.getUploaderId().equals(currentUserId));

        // 获取版本号
        ImCloudFileVersion latestVersion = cloudFileVersionMapper.selectLatestVersion(cloudFile.getId());
        if (latestVersion != null) {
            vo.setLatestVersion(latestVersion.getVersionNumber());
        } else {
            vo.setLatestVersion(1);
        }

        return vo;
    }

    /**
     * 生成分享码
     */
    private String generateShareCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    /**
     * 生成分享链接
     */
    private String generateShareLink(String shareCode) {
        // 返回相对路径，前端拼接域名
        return "/share/" + shareCode;
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(Long size) {
        return com.itxinfei.im.util.FileUtils.formatFileSize(size != null ? size : 0L);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImCloudFileVO saveFromMessage(Long messageId, Long folderId, Long userId) {
        // 1. 获取消息内容
        ImMessage message = messageMapper.selectImMessageById(messageId);
        if (message == null) {
            BusinessExceptionHelper.throwMessageNotFound();
        }

        // 2. 校验类型
        String type = message.getMessageType();
        if (!MESSAGE_TYPE_FILE.equalsIgnoreCase(type) && !MESSAGE_TYPE_IMAGE.equalsIgnoreCase(type)) {
            throw new BusinessException("只能保存文件或图片消息");
        }

        // 3. 解析消息内容获取资产ID
        String decryptedContent = encryptionUtil.decryptMessage(message.getContent());
        Long fileAssetId = null;
        String fileName = DEFAULT_FILE_NAME;
        Long fileSize = 0L;

        try {
            tools.jackson.databind.JsonNode json = new tools.jackson.databind.ObjectMapper().readTree(decryptedContent);
            fileAssetId = json.has("fileAssetId") ? json.get("fileAssetId").asLong() : null;
            fileName = json.has("name") ? json.get("name").asText() : DEFAULT_FILE_NAME;
            fileSize = json.has("size") ? json.get("size").asLong() : 0L;
        } catch (Exception e) {
            logger.warn("解析文件消息内容失败，尝试降级处理", e);
        }

        if (fileAssetId == null) {
            throw new BusinessException("消息中不包含有效的文件资产信息");
        }

        // 4. 获取原始资产
        ImFileAsset asset = fileAssetMapper.selectById(fileAssetId);
        if (asset == null) {
            throw new BusinessException("原始文件资产已失效");
        }

        // 5. 创建云盘文件记录 (关联同一个 AssetID，实现零拷贝保存)
        ImCloudFile cloudFile = new ImCloudFile();
        cloudFile.setFileAssetId(fileAssetId);
        cloudFile.setFolderId(folderId);
        cloudFile.setFileName(fileName != null ? fileName : asset.getFileName());
        cloudFile.setFileSize(fileSize != null && fileSize > 0 ? fileSize : asset.getFileSize());
        cloudFile.setFileType(asset.getFileType());
        cloudFile.setFileExt(asset.getFileExt());
        cloudFile.setUploaderId(userId);
        cloudFile.setDownloadCount(0);
        cloudFile.setPreviewCount(0);
        cloudFile.setAccessPermission(ACCESS_PERMISSION_PRIVATE);
        cloudFile.setIsDeleted(false);
        cloudFile.setCreateTime(LocalDateTime.now());
        cloudFile.setUpdateTime(LocalDateTime.now());

        SysUser uploader = userMapper.selectImUserById(userId);
        if (uploader != null) {
            cloudFile.setUploaderName(uploader.getNickName());
        }

        cloudFileMapper.insert(cloudFile);

        logger.info("聊天文件保存到云盘成功: messageId={}, cloudFileId={}, userId={}", messageId, cloudFile.getId(), userId);
        return convertToVO(cloudFile, userId);
    }
}
