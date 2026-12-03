package com.itxinfei.xfim.im.service.impl;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImFileAsset;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.mapper.ImFileAssetMapper;
import com.itxinfei.xfim.im.service.ImFilePreviewService;
import com.itxinfei.xfim.im.service.ImObjectStorageService;
import com.itxinfei.xfim.im.vo.file.ImFilePreviewInfoVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

/**
 * 文件预览服务实现
 *
 * @author itxinfei
 */
@Service
public class ImFilePreviewServiceImpl implements ImFilePreviewService {

    private static final Logger log = LoggerFactory.getLogger(ImFilePreviewServiceImpl.class);

    @Autowired
    private ImFileAssetMapper fileAssetMapper;

    @Autowired
    private ImObjectStorageService objectStorage;

    @Value("${im.security.file.preview.thumbnail-dir:thumbnails/}")
    private String thumbnailDir;

    /** 支持预览的图片格式 */
    private static final Set<String> IMAGE_FORMATS = new HashSet<>(Arrays.asList(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg"
    ));

    /** 支持预览的文档格式 */
    private static final Set<String> DOCUMENT_FORMATS = new HashSet<>(Arrays.asList(
            "pdf", "txt", "md", "json", "xml"
    ));

    /** 支持预览的视频格式 */
    private static final Set<String> VIDEO_FORMATS = new HashSet<>(Arrays.asList(
            "mp4", "webm", "ogg"
    ));

    /** 支持预览的音频格式 */
    private static final Set<String> AUDIO_FORMATS = new HashSet<>(Arrays.asList(
            "mp3", "wav", "ogg", "flac", "aac"
    ));

    @Override
    public ImFilePreviewInfoVO getPreviewInfo(Long fileId, Long userId) {
        ImFileAsset fileAsset = fileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            throw new BusinessException("文件不存在");
        }

        ImFilePreviewInfoVO vo = new ImFilePreviewInfoVO();
        vo.setFileId(fileAsset.getId());
        vo.setFileName(fileAsset.getFileName());
        vo.setFileType(fileAsset.getFileType());
        vo.setFileExtension(fileAsset.getFileExt());
        vo.setFileSize(fileAsset.getFileSize());

        String extension = fileAsset.getFileExt() != null ? fileAsset.getFileExt().toLowerCase() : "";

        // 确定预览类型
        if (IMAGE_FORMATS.contains(extension)) {
            vo.setPreviewType("image");
            vo.setCanPreview(true);
            vo.setSupportedFormats(Arrays.asList("original", "thumbnail"));

            // 获取图片尺寸
            if (fileAsset.getFilePath() != null) {
                getImageDimensions(fileAsset.getFilePath(), vo);
            }
        } else if (DOCUMENT_FORMATS.contains(extension)) {
            vo.setPreviewType("pdf");
            vo.setCanPreview(true);
            vo.setSupportedFormats(Arrays.asList("original"));
        } else if (VIDEO_FORMATS.contains(extension)) {
            vo.setPreviewType("video");
            vo.setCanPreview(true);
            vo.setSupportedFormats(Arrays.asList("original"));
        } else if (AUDIO_FORMATS.contains(extension)) {
            vo.setPreviewType("audio");
            vo.setCanPreview(true);
            vo.setSupportedFormats(Arrays.asList("original"));
        } else {
            // Office文档等暂不支持直接预览
            vo.setPreviewType("office");
            vo.setCanPreview(false);
            vo.setSupportedFormats(Collections.emptyList());
        }

        // 设置预览URL
        String fileUrl = objectStorage.getUrl(fileAsset.getFilePath());
        vo.setPreviewUrl(fileUrl);
        vo.setDownloadUrl(fileUrl);

        // 生成缩略图（仅图片）
        if ("image".equals(vo.getPreviewType())) {
            String thumbnailUrl = generateThumbnail(fileId, 200, 200, userId);
            vo.setThumbnailUrl(thumbnailUrl);
        }

        return vo;
    }

    @Override
    public String generateThumbnail(Long fileId, Integer width, Integer height, Long userId) {
        ImFileAsset fileAsset = fileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            throw new BusinessException("文件不存在");
        }

        if (fileAsset.getFilePath() == null) {
            throw new BusinessException("文件路径不存在");
        }

        try {
            // 读取原图
            BufferedImage originalImage;
            try (InputStream in = objectStorage.get(fileAsset.getFilePath())) {
                originalImage = ImageIO.read(in);
            }
            if (originalImage == null) {
                throw new BusinessException("无法读取图片");
            }

            // 计算缩略图尺寸（保持宽高比）
            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();

            int targetWidth = width != null ? width : 200;
            int targetHeight = height != null ? height : 200;

            double widthRatio = (double) targetWidth / originalWidth;
            double heightRatio = (double) targetHeight / originalHeight;
            double ratio = Math.min(widthRatio, heightRatio);

            int thumbnailWidth = (int) (originalWidth * ratio);
            int thumbnailHeight = (int) (originalHeight * ratio);

            // 生成缩略图
            BufferedImage thumbnailImage = new BufferedImage(thumbnailWidth, thumbnailHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = thumbnailImage.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(originalImage, 0, 0, thumbnailWidth, thumbnailHeight, null);
            g.dispose();

            // 保存缩略图（写入对象存储）
            String dateDir = LocalDateTime.now().format(SystemConstants.DATE_FORMAT_SLASH);
            String thumbnailFileName = "thumb_" + fileAsset.getId() + "_" + width + "x" + height + ".jpg";
            String thumbnailKey = thumbnailDir + dateDir + "/" + thumbnailFileName;
            if (thumbnailKey.startsWith("/")) {
                thumbnailKey = thumbnailKey.substring(1);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(thumbnailImage, "jpg", baos);
            byte[] thumbBytes = baos.toByteArray();
            try (ByteArrayInputStream bis = new ByteArrayInputStream(thumbBytes)) {
                objectStorage.put(thumbnailKey, bis, thumbBytes.length, "image/jpeg");
            }

            // 返回缩略图URL
            return objectStorage.getUrl(thumbnailKey);

        } catch (IOException e) {
            log.error("生成缩略图失败", e);
            throw new BusinessException("生成缩略图失败");
        }
    }

    @Override
    public String getPreviewUrl(Long fileId, String format, Long userId) {
        ImFileAsset fileAsset = fileAssetMapper.selectById(fileId);
        if (fileAsset == null) {
            throw new BusinessException("文件不存在");
        }

        switch (format) {
            case "thumbnail":
                return generateThumbnail(fileId, 200, 200, userId);
            case "image":
            case "pdf":
            case "html":
                // 对于PDF/Office等，需要转换后返回URL
                // 这里简化处理，直接返回原文件URL
                return objectStorage.getUrl(fileAsset.getFilePath());
            default:
                return objectStorage.getUrl(fileAsset.getFilePath());
        }
    }

    @Override
    public Boolean isPreviewSupported(String fileType) {
        if (fileType == null) {
            return false;
        }

        String extension = fileType.toLowerCase();
        return IMAGE_FORMATS.contains(extension) ||
                DOCUMENT_FORMATS.contains(extension) ||
                VIDEO_FORMATS.contains(extension) ||
                AUDIO_FORMATS.contains(extension);
    }

    /**
     * 获取图片尺寸
     *
     * @param objectKey 对象存储键
     * @param vo 预览信息VO
     */
    private void getImageDimensions(String objectKey, ImFilePreviewInfoVO vo) {
        try {
            if (!objectStorage.exists(objectKey)) {
                return;
            }
            BufferedImage image;
            try (InputStream in = objectStorage.get(objectKey)) {
                image = ImageIO.read(in);
            }
            if (image != null) {
                vo.setWidth(image.getWidth());
                vo.setHeight(image.getHeight());
            }
        } catch (IOException e) {
            log.warn("获取图片尺寸失败: key={}", objectKey, e);
        }
    }
}
