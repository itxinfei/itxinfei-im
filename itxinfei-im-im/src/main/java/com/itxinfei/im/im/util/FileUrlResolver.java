package com.itxinfei.im.im.util;

import com.itxinfei.im.im.domain.ImFileAsset;
import com.itxinfei.im.im.domain.ImMessage;
import com.itxinfei.im.im.mapper.ImFileAssetMapper;
import com.itxinfei.im.im.service.ImObjectStorageService;
import com.itxinfei.im.im.vo.message.ImMessageVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 文件访问地址解析
 *
 * <p>库里只存对象键（或已废弃的历史 URL），对外输出时统一定时换出可访问地址：
 * 预签名模式下每次读取现签，避免把带时效的链接落库导致过期后 404。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class FileUrlResolver {

    private static final Logger log = LoggerFactory.getLogger(FileUrlResolver.class);

    @Autowired
    private ImFileAssetMapper fileAssetMapper;

    @Autowired
    private ImObjectStorageService objectStorage;

    /**
     * 凭 fileId 查文件资产（文件/图片消息落库时只存 fileId，文件名、大小、对象键读时反查）
     *
     * @param fileId 文件资产ID
     * @return 资产，查不到或异常返回 null
     */
    public ImFileAsset findAsset(Long fileId) {
        if (fileId == null || fileId <= 0) {
            return null;
        }
        try {
            return fileAssetMapper.selectById(fileId);
        } catch (Exception e) {
            log.warn("查询文件资产失败: fileId={}, msg={}", fileId, e.getMessage());
            return null;
        }
    }

    /**
     * 把存储值换成可访问地址：http(s) 开头原样返回，否则当作对象键按当前存储配置换取
     *
     * @param rawUrl 对象键或历史 URL
     * @return 可访问地址，无法解析返回 null
     */
    public String resolveUrl(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            return null;
        }
        String value = rawUrl.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return value;
        }
        try {
            return objectStorage.getUrl(value);
        } catch (Exception e) {
            log.warn("换取文件访问地址失败: key={}, msg={}", value, e.getMessage());
            return null;
        }
    }

    /**
     * 消息 VO 的文件字段补全：fileId / fileName / fileSize / fileType / 可访问 fileUrl
     *
     * @param message 数据库消息
     * @param vo      待返回给前端的 VO
     */
    public void enrich(ImMessage message, ImMessageVO vo) {
        if (message == null || vo == null) {
            return;
        }
        Long fileId = message.getFileId();
        vo.setFileId(fileId);

        String rawUrl = message.getFileUrl();
        if (fileId != null && fileId > 0) {
            ImFileAsset asset = findAsset(fileId);
            if (asset != null) {
                if (!StringUtils.hasText(vo.getFileName())) {
                    vo.setFileName(asset.getFileName());
                }
                if (vo.getFileSize() == null) {
                    vo.setFileSize(asset.getFileSize());
                }
                if (StringUtils.hasText(asset.getFileType())) {
                    vo.setFileType(asset.getFileType());
                }
                rawUrl = asset.getFilePath();
            }
        }

        String url = resolveUrl(rawUrl);
        if (url != null) {
            vo.setFileUrl(url);
        } else {
            // 换取失败（如对象存储凭据错误、桶不可达）时清空：
            // 上面 BeanUtils.copyProperties 已把库里的裸对象键拷进 VO，若原样返回，前端会当成相对路径解析成裂图
            vo.setFileUrl(null);
        }
        if (!StringUtils.hasText(vo.getFileType()) && StringUtils.hasText(vo.getFileName())) {
            vo.setFileType(inferFileType(vo.getFileName()));
        }
    }

    /**
     * 按扩展名推断文件大类
     *
     * @param fileName 文件名
     * @return image/video/audio/document/other
     */
    public String inferFileType(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "other";
        }
        String ext = fileName.substring(dot + 1).toLowerCase();
        if (ext.matches("jpg|jpeg|png|gif|bmp|webp|svg")) {
            return "image";
        }
        if (ext.matches("mp4|avi|mkv|mov|wmv|flv|webm")) {
            return "video";
        }
        if (ext.matches("mp3|wav|flac|aac|ogg|m4a|amr")) {
            return "audio";
        }
        if (ext.matches("pdf|doc|docx|xls|xlsx|ppt|pptx|txt|md|csv")) {
            return "document";
        }
        return "other";
    }
}
