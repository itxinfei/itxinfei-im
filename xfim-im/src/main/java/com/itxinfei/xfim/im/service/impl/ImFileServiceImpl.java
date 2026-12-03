package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImFileAsset;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImFileAssetMapper;
import com.itxinfei.xfim.im.service.ImFileService;
import com.itxinfei.xfim.im.service.ImObjectStorageService;
import com.itxinfei.xfim.im.util.BusinessExceptionHelper;
import com.itxinfei.xfim.im.util.FileUtils;
import com.itxinfei.xfim.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.xfim.im.vo.file.ImFileVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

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

    @Autowired
    private ImObjectStorageService objectStorage;

    @Autowired
    private com.itxinfei.xfim.im.config.ImStorageProperties storageProperties;

    @Autowired
    private com.itxinfei.xfim.im.config.ImConfig imConfig;

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("asyncExecutor")
    private java.util.concurrent.Executor asyncExecutor;

    /** 缩略图最大宽度（像素） */
    private static final int THUMB_MAX_WIDTH = 200;

    @Override
    public ImFileVO uploadFile(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            BusinessExceptionHelper.throwFileEmpty();
        }

        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtils.getFileExtension(originalFilename);
        String fileType = FileUtils.getFileType(fileExtension);

        // 对象键用随机名，避免同名文件互相覆盖；file_name 存原始名，聊天里要显示用户认得的文件名，
        // 之前这里把 UUID 名直接写进 file_name，导致任何文件发出去都变成一串 uuid.xxx
        String storedName = UUID.randomUUID().toString() + "." + fileExtension;
        String datePath = LocalDate.now().format(SystemConstants.DATE_FORMAT_SLASH);
        String relativePath = datePath + "/" + storedName;

        objectStorage.put(relativePath, file, file.getContentType());

        ImFileAsset fileAsset = new ImFileAsset();
        fileAsset.setFileName(displayNameOf(originalFilename, storedName));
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

    /**
     * 展示用文件名：剥掉部分客户端带上的本地路径，清掉换行/制表等控制字符，限长 200。
     * <p>originalFilename 在不同浏览器下可能是 {@code a.png}，也可能是 {@code C:\Users\x\a.png}；
     * 直接入库会污染聊天展示位与下载响应头（换行还会造成头注入）。</p>
     *
     * @param originalFilename 客户端原名
     * @param fallback         清洗后为空时的兜底（对象存储名）
     * @return 可安全展示的文件名
     */
    private String displayNameOf(String originalFilename, String fallback) {
        if (!StringUtils.hasText(originalFilename)) {
            return fallback;
        }
        String name = originalFilename.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0 && slash < name.length() - 1) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\r\\n\\t\\u0000]", "").trim();
        if (!StringUtils.hasText(name) || ".".equals(name) || "..".equals(name)) {
            return fallback;
        }
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    @Override
    public void downloadFile(Long fileId, Long userId) {
        ImFileAsset fileAsset = imFileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            BusinessExceptionHelper.throwFileNotFound();
        }
        // 访问权限在接口入口统一校验（上传者本人 / 引用该文件的会话有效成员），这里只负责记下载次数。
        // 原先这里硬性要求「必须是上传者」，导致聊天里收到文件的对方永远下载不了。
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

    @Override
    public com.itxinfei.xfim.im.vo.file.ImFileDirectUploadVO initDirectUpload(String fileName, Long fileSize,
                                                                        String contentType, String md5, Long userId) {
        if (fileName == null || fileName.isBlank()) {
            throw new BusinessException("文件名不能为空");
        }
        String ext = FileUtils.getFileExtension(fileName);
        if (ext == null || ext.isEmpty()) {
            throw new BusinessException("文件缺少扩展名");
        }
        validateSizeAndExt(ext, fileSize);

        String cleanMd5 = (md5 == null || md5.isBlank()) ? null : md5.trim().toLowerCase();
        com.itxinfei.xfim.im.vo.file.ImFileDirectUploadVO vo = new com.itxinfei.xfim.im.vo.file.ImFileDirectUploadVO();
        vo.setFileName(fileName);
        vo.setExpiresInSeconds(storageProperties.getMinio().getPresignExpirySeconds());

        // 秒传：同 md5 已有 ACTIVE 资产且对象仍在，直接复用对象键，字节不用再传
        if (cleanMd5 != null) {
            // 用 selectList + limit 1：selectOne 会额外追加 LIMIT 2 校验，与 last("limit 1") 冲突
            List<ImFileAsset> candidates = imFileAssetMapper.selectList(new LambdaQueryWrapper<ImFileAsset>()
                    .eq(ImFileAsset::getMd5, cleanMd5)
                    .eq(ImFileAsset::getStatus, "ACTIVE")
                    .last("limit 1"));
            ImFileAsset existing = candidates.isEmpty() ? null : candidates.get(0);
            if (existing != null && objectStorage.exists(existing.getFilePath())) {
                ImFileAsset asset = new ImFileAsset();
                asset.setFileName(fileName);
                asset.setFilePath(existing.getFilePath());
                asset.setFileSize(existing.getFileSize());
                asset.setFileType(FileUtils.getFileType(ext));
                asset.setFileExt(ext);
                asset.setMd5(cleanMd5);
                asset.setThumbPath(existing.getThumbPath());
                asset.setUploaderId(userId);
                asset.setDownloadCount(0);
                asset.setStatus("ACTIVE");
                asset.setCreateTime(LocalDateTime.now());
                imFileAssetMapper.insert(asset);

                vo.setFileId(asset.getId());
                vo.setObjectKey(existing.getFilePath());
                vo.setFast(Boolean.TRUE);
                vo.setFileUrl(objectStorage.getUrl(existing.getFilePath()));
                logger.info("文件秒传命中: md5={}, fileId={}", cleanMd5, asset.getId());
                return vo;
            }
        }

        // 新建待上传资产，返回预签名 PUT 地址（local 存储返回 null，客户端需降级走 /upload）
        String objectKey = LocalDate.now().format(SystemConstants.DATE_FORMAT_SLASH)
                + "/" + UUID.randomUUID() + "." + ext;
        ImFileAsset asset = new ImFileAsset();
        asset.setFileName(fileName);
        asset.setFilePath(objectKey);
        asset.setFileSize(fileSize == null ? 0L : fileSize);
        asset.setFileType(FileUtils.getFileType(ext));
        asset.setFileExt(ext);
        asset.setMd5(cleanMd5);
        asset.setUploaderId(userId);
        asset.setDownloadCount(0);
        asset.setStatus("UPLOADING");
        asset.setCreateTime(LocalDateTime.now());
        imFileAssetMapper.insert(asset);

        vo.setFileId(asset.getId());
        vo.setObjectKey(objectKey);
        vo.setUploadUrl(objectStorage.presignedPutUrl(objectKey, contentType));
        return vo;
    }

    @Override
    public ImFileVO confirmDirectUpload(Long fileId, Long userId) {
        ImFileAsset asset = imFileAssetMapper.selectById(fileId);
        if (asset == null) {
            BusinessExceptionHelper.throwFileNotFound();
        }
        if (!userId.equals(asset.getUploaderId())) {
            throw new BusinessException("无权确认此文件");
        }
        if (!objectStorage.exists(asset.getFilePath())) {
            throw new BusinessException("对象尚未上传完成，请重试");
        }

        if (!"ACTIVE".equals(asset.getStatus())) {
            asset.setStatus("ACTIVE");
            imFileAssetMapper.updateById(asset);
        }
        generateThumbnailAsync(asset);
        return convertToVO(asset);
    }

    /**
     * 校验大小与扩展名白名单（沿用 im.message.file 配置）
     */
    private void validateSizeAndExt(String ext, Long fileSize) {
        com.itxinfei.xfim.im.config.ImConfig.File fileCfg = imConfig.getFile();
        if (fileCfg == null) {
            return;
        }
        Integer maxMb = fileCfg.getMaxSizeMb();
        if (maxMb != null && fileSize != null && fileSize > maxMb.longValue() * 1024L * 1024L) {
            throw new BusinessException("文件超过大小限制: " + maxMb + "MB");
        }
        java.util.List<String> allow = fileCfg.getAllowExt();
        if (allow != null && !allow.isEmpty()
                && allow.stream().noneMatch(a -> a.equalsIgnoreCase(ext))) {
            throw new BusinessException("不支持的文件类型: " + ext);
        }
    }

    /**
     * 异步生成图片缩略图（宽不超过 200px），落同桶 *_thumb.jpg 并回写 thumb_path
     */
    private void generateThumbnailAsync(ImFileAsset asset) {
        String ext = asset.getFileExt();
        if (ext == null || !(ext.equalsIgnoreCase("jpg") || ext.equalsIgnoreCase("jpeg")
                || ext.equalsIgnoreCase("png") || ext.equalsIgnoreCase("webp")
                || ext.equalsIgnoreCase("bmp"))) {
            return;
        }
        final String key = asset.getFilePath();
        final Long id = asset.getId();
        asyncExecutor.execute(() -> {
            try (java.io.InputStream in = objectStorage.get(key)) {
                java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(in);
                if (src == null || src.getWidth() <= THUMB_MAX_WIDTH) {
                    return;
                }
                int targetH = Math.max((int) Math.round(src.getHeight()
                        * (THUMB_MAX_WIDTH / (double) src.getWidth())), 1);
                java.awt.image.BufferedImage thumb = new java.awt.image.BufferedImage(
                        THUMB_MAX_WIDTH, targetH, java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = thumb.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(src, 0, 0, THUMB_MAX_WIDTH, targetH, null);
                g.dispose();

                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                javax.imageio.ImageIO.write(thumb, "jpg", bos);
                String thumbKey = key.replaceAll("\\.[^./]+$", "") + "_thumb.jpg";
                objectStorage.put(thumbKey, new java.io.ByteArrayInputStream(bos.toByteArray()),
                        bos.size(), "image/jpeg");

                ImFileAsset update = new ImFileAsset();
                update.setId(id);
                update.setThumbPath(thumbKey);
                imFileAssetMapper.updateById(update);
                logger.info("缩略图生成完成: fileId={}, thumb={}", id, thumbKey);
            } catch (Exception e) {
                logger.warn("缩略图生成失败: fileId={}, msg={}", id, e.getMessage());
            }
        });
    }

    private ImFileVO convertToVO(ImFileAsset asset) {
        ImFileVO vo = new ImFileVO();
        BeanUtils.copyProperties(asset, vo);
        vo.setFileId(asset.getId());
        vo.setFileExtension(asset.getFileExt());
        vo.setFileUrl(objectStorage.getUrl(asset.getFilePath()));
        vo.setThumbUrl(asset.getThumbPath() == null ? null : objectStorage.getUrl(asset.getThumbPath()));
        vo.setStatus(asset.getStatus());
        vo.setUploadTime(asset.getCreateTime().format(SystemConstants.DATETIME_FORMAT_STANDARD));
        vo.setDeleted("DELETED".equals(asset.getStatus()));
        return vo;
    }
}
