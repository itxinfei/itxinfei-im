package com.itxinfei.im.service.impl;

import com.itxinfei.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.im.constant.SystemConstants;
import com.itxinfei.im.domain.ImFileAsset;
import com.itxinfei.im.exception.BusinessException;
import com.itxinfei.im.mapper.ImFileAssetMapper;
import com.itxinfei.im.service.ImFileService;
import com.itxinfei.im.util.BusinessExceptionHelper;
import com.itxinfei.im.util.FileUtils;
import com.itxinfei.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.im.vo.file.ImFileVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 文件服务实现
 *
 * @author itxinfei
 */
@Service
public class ImFileServiceImpl implements ImFileService {

    private static final Logger logger = LoggerFactory.getLogger(ImFileServiceImpl.class);

    @Autowired
    private ImFileAssetMapper imFileAssetMapper;

    @Value("${file.upload.path}")
    private String uploadPath;

    @Value("${file.upload.url-prefix}")
    private String urlPrefix;

    @Override
    public ImFileVO uploadFile(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            BusinessExceptionHelper.throwFileEmpty();
        }

        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);
        String fileType = FileUtils.getFileType(fileExtension);

        String fileName = UUID.randomUUID().toString() + "." + fileExtension;
        String datePath = LocalDate.now().format(SystemConstants.DATE_FORMAT_SLASH);
        String relativePath = datePath + "/" + fileName;

        File canonicalUploadPath = null;
        File targetFile = null;
        try {
            canonicalUploadPath = new File(uploadPath).getCanonicalFile();
            targetFile = new File(canonicalUploadPath, relativePath);

            String canonicalPath = targetFile.getCanonicalPath();
            if (!canonicalPath.startsWith(canonicalUploadPath.getCanonicalPath() + File.separator)) {
                BusinessExceptionHelper.throwInvalidFilePath();
            }

            File parentDir = targetFile.getParentFile();
            if (!parentDir.exists()) {
                parentDir.mkdirs();
            }

            file.transferTo(targetFile);
        } catch (IOException e) {
            // 清理上传失败时的残留文件
            if (targetFile != null && targetFile.exists()) {
                targetFile.delete();
            }
            logger.error("文件上传失败: {}", e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }

        ImFileAsset fileAsset = new ImFileAsset();
        fileAsset.setFileName(fileName);
        fileAsset.setFilePath(relativePath);
        fileAsset.setFileSize(file.getSize());
        fileAsset.setFileType(fileType);
        fileAsset.setFileExt(fileExtension);
        fileAsset.setUploaderId(userId);
        fileAsset.setCreateTime(LocalDateTime.now());
        fileAsset.setDownloadCount(0);
        fileAsset.setStatus("ACTIVE");

        imFileAssetMapper.insert(fileAsset);

        return convertToVO(fileAsset);
    }

    @Override
    public List<ImFileVO> uploadFiles(List<MultipartFile> files, Long userId) {
        List<ImFileVO> result = new ArrayList<>();
        for (MultipartFile file : files) {
            result.add(uploadFile(file, userId));
        }
        return result;
    }

    @Override
    public void downloadFile(Long fileId, Long userId) {
        ImFileAsset fileAsset = imFileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            BusinessExceptionHelper.throwFileNotFound();
        }
        // 授权校验：验证文件是否属于当前用户
        if (!userId.equals(fileAsset.getUploaderId())) {
            throw new BusinessException("无权下载此文件");
        }

        // 原子递增下载次数
        imFileAssetMapper.incrementDownloadCount(fileId);
    }

    @Override
    public void deleteFile(Long fileId, Long userId) {
        ImFileAsset fileAsset = imFileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            BusinessExceptionHelper.throwFileNotFound();
        }
        // 授权校验：验证文件是否属于当前用户
        if (!userId.equals(fileAsset.getUploaderId())) {
            throw new BusinessException("无权删除此文件");
        }

        fileAsset.setStatus("DELETED");
        imFileAssetMapper.updateById(fileAsset);
    }

    @Override
    public void batchDeleteFiles(List<Long> fileIds, Long userId) {
        if (fileIds == null || fileIds.isEmpty()) {
            return;
        }

        // 批量查询所有文件
        List<ImFileAsset> files = imFileAssetMapper.selectBatchIds(fileIds);

        // 校验所有权
        List<Long> unauthorizedIds = files.stream()
                .filter(f -> !userId.equals(f.getUploaderId()))
                .map(ImFileAsset::getId)
                .collect(Collectors.toList());
        if (!unauthorizedIds.isEmpty()) {
            throw new BusinessException("无权删除文件: " + unauthorizedIds);
        }

        // 批量软删除
        List<ImFileAsset> toDelete = files.stream()
                .filter(f -> "ACTIVE".equals(f.getStatus()))
                .peek(f -> f.setStatus("DELETED"))
                .collect(Collectors.toList());
        for (ImFileAsset fileAsset : toDelete) {
            imFileAssetMapper.updateById(fileAsset);
        }
    }

    @Override
    public List<ImFileVO> getFileList(Long userId, String fileType) {
        LambdaQueryWrapper<ImFileAsset> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ImFileAsset::getUploaderId, userId)
               .eq(ImFileAsset::getStatus, "ACTIVE");
        if (fileType != null && !fileType.isEmpty()) {
            wrapper.eq(ImFileAsset::getFileType, fileType);
        }
        List<ImFileAsset> list = imFileAssetMapper.selectList(wrapper);
        List<ImFileVO> result = new ArrayList<>();
        for (ImFileAsset asset : list) {
            result.add(convertToVO(asset));
        }
        return result;
    }

    @Override
    public ImFileVO getFileById(Long fileId) {
        ImFileAsset fileAsset = imFileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            throw new BusinessException("文件不存在");
        }
        return convertToVO(fileAsset);
    }

    @Override
    public ImFileStatisticsVO getStorageStatistics() {
        ImFileStatisticsVO vo = new ImFileStatisticsVO();
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(30);

        Long totalFiles = imFileAssetMapper.countTotalFiles(startDate, today);
        Long todayUploads = imFileAssetMapper.countTodayUploads(today);
        Long totalStorage = imFileAssetMapper.countTotalStorage();
        Long totalDownloads = imFileAssetMapper.countTotalDownloads(startDate, today);

        vo.setTotalFiles(totalFiles.intValue());
        vo.setTodayUploads(todayUploads.intValue());
        vo.setTotalStorageSize(totalStorage);
        vo.setTotalDownloads(totalDownloads.intValue());

        return vo;
    }

    private ImFileVO convertToVO(ImFileAsset asset) {
        ImFileVO vo = new ImFileVO();
        BeanUtils.copyProperties(asset, vo);
        vo.setFileId(asset.getId());
        vo.setFileExtension(asset.getFileExt());
        vo.setFileUrl(urlPrefix + asset.getFilePath());
        vo.setUploadTime(asset.getCreateTime().format(SystemConstants.DATETIME_FORMAT_STANDARD));
        vo.setDeleted("DELETED".equals(asset.getStatus()));
        return vo;
    }
}
