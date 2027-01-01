package com.itxinfei.im.im.service.impl;

import com.itxinfei.im.im.exception.BusinessException;
import com.itxinfei.im.im.service.ImObjectStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * 本地磁盘存储实现（默认）
 *
 * @author itxinfei（心飞为你飞）
 */
@Service
@ConditionalOnProperty(name = "file.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalObjectStorageServiceImpl implements ImObjectStorageService {

    private static final Logger logger = LoggerFactory.getLogger(LocalObjectStorageServiceImpl.class);

    @Value("${file.upload.path}")
    private String uploadPath;

    @Value("${file.upload.url-prefix}")
    private String urlPrefix;

    @Override
    public String type() {
        return "local";
    }

    @Override
    public void put(String objectKey, MultipartFile file, String contentType) {
        File target = resolve(objectKey);
        try {
            File parent = target.getParentFile();
            if (!parent.exists() && !parent.mkdirs()) {
                throw new BusinessException("无法创建上传目录");
            }
            file.transferTo(target);
        } catch (IOException e) {
            logger.error("本地文件写入失败: key={}, msg={}", objectKey, e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }
    }

    @Override
    public void put(String objectKey, InputStream in, long size, String contentType) {
        File target = resolve(objectKey);
        try {
            File parent = target.getParentFile();
            if (!parent.exists() && !parent.mkdirs()) {
                throw new BusinessException("无法创建上传目录");
            }
            Files.copy(in, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            logger.error("本地文件写入失败: key={}, msg={}", objectKey, e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }
    }

    @Override
    public InputStream get(String objectKey) {
        File target = resolve(objectKey);
        if (!target.exists()) {
            throw new BusinessException("文件不存在");
        }
        try {
            return Files.newInputStream(target.toPath());
        } catch (IOException e) {
            throw new BusinessException("文件读取失败");
        }
    }

    @Override
    public void delete(String objectKey) {
        File target = resolve(objectKey);
        if (target.exists() && !target.delete()) {
            logger.warn("本地文件删除失败: {}", objectKey);
        }
    }

    @Override
    public boolean exists(String objectKey) {
        return resolve(objectKey).exists();
    }

    @Override
    public String getUrl(String objectKey) {
        String prefix = (urlPrefix != null && urlPrefix.endsWith("/"))
                ? urlPrefix.substring(0, urlPrefix.length() - 1) : urlPrefix;
        String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        return prefix + "/" + key;
    }

    /**
     * 本地磁盘不支持客户端直传，返回 null，由业务层降级为后端中转上传
     */
    @Override
    public String presignedPutUrl(String objectKey, String contentType) {
        return null;
    }

    @Override
    public String getLocalAbsolutePath(String objectKey) {
        return resolve(objectKey).getPath();
    }

    @Override
    public long statSize(String objectKey) {
        File target = resolve(objectKey);
        return target.exists() ? target.length() : -1;
    }

    /**
     * 本地磁盘无服务端合并能力，固定返回 false，由调用方降级为 concatObjects
     */
    @Override
    public boolean composeObjects(String targetKey, java.util.List<String> sourceKeys, String contentType) {
        return false;
    }

    @Override
    public void concatObjects(String targetKey, java.util.List<String> sourceKeys, String contentType) {
        File target = resolve(targetKey);
        try {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new BusinessException("无法创建上传目录");
            }
            try (java.io.OutputStream out = Files.newOutputStream(target.toPath())) {
                for (String key : sourceKeys) {
                    File src = resolve(key);
                    if (!src.exists()) {
                        throw new BusinessException("分片文件丢失: " + key);
                    }
                    Files.copy(src.toPath(), out);
                }
            }
        } catch (IOException e) {
            logger.error("本地文件拼接失败: key={}, msg={}", targetKey, e.getMessage(), e);
            throw new BusinessException("文件合并失败");
        }
    }

    @Override
    public boolean isLocal() {
        return true;
    }

    /**
     * 解析并校验目标文件，禁止越出上传根目录
     */
    private File resolve(String objectKey) {
        try {
            File root = new File(uploadPath).getCanonicalFile();
            String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
            if (key.contains("..")) {
                throw new BusinessException("非法文件路径");
            }
            File target = new File(root, key).getCanonicalFile();
            if (!target.getPath().startsWith(root.getPath() + File.separator)) {
                throw new BusinessException("非法文件路径");
            }
            return target;
        } catch (IOException e) {
            throw new BusinessException("非法文件路径");
        }
    }
}
