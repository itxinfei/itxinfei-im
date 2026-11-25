package com.itxinfei.im.service.impl;

import com.itxinfei.im.config.ImStorageProperties;
import com.itxinfei.im.exception.BusinessException;
import com.itxinfei.im.service.ImObjectStorageService;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 对象存储实现
 *
 * <p>objectKey 即桶内对象名；bucket 不存在时启动自动创建（失败只告警，不阻塞启动）。</p>
 *
 * @author itxinfei
 */
@Service
@ConditionalOnProperty(name = "file.storage.type", havingValue = "minio")
public class MinioObjectStorageServiceImpl implements ImObjectStorageService {

    private static final Logger logger = LoggerFactory.getLogger(MinioObjectStorageServiceImpl.class);

    private final ImStorageProperties properties;

    private MinioClient client;

    public MinioObjectStorageServiceImpl(ImStorageProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        ImStorageProperties.Minio cfg = properties.getMinio();
        this.client = MinioClient.builder()
                .endpoint(cfg.getEndpoint())
                .credentials(cfg.getAccessKey(), cfg.getSecretKey())
                .build();
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(cfg.getBucket()).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(cfg.getBucket()).build());
                logger.info("MinIO 桶已自动创建: {}", cfg.getBucket());
            }
            if (cfg.isAnonymousReadPolicy()) {
                applyAnonymousReadPolicy(cfg.getBucket());
            } else {
                removeAnonymousReadPolicy(cfg.getBucket());
            }
        } catch (Exception e) {
            logger.warn("MinIO 初始化检查失败（服务可能暂不可达）: {}", e.getMessage());
        }
    }

    /**
     * 给桶设置匿名只读策略：urlMode=direct 时前端拿到的直连链接必须能匿名 GET
     */
    private void applyAnonymousReadPolicy(String bucket) {
        String policy = "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\","
                + "\"Principal\":{\"AWS\":[\"*\"]},"
                + "\"Action\":[\"s3:GetObject\",\"s3:GetObjectVersion\"],"
                + "\"Resource\":[\"arn:aws:s3:::" + bucket + "/*\"]}]}";
        try {
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
            logger.info("MinIO 桶已设置匿名只读策略: {}", bucket);
        } catch (Exception e) {
            logger.warn("MinIO 匿名只读策略设置失败（直连链接可能 403）: {}", e.getMessage());
        }
    }

    @Override
    public String type() {
        return "minio";
    }

    /**
     * 移除桶的匿名只读策略（urlMode=presigned 时桶必须私有，否则链接绕过签名）
     */
    private void removeAnonymousReadPolicy(String bucket) {
        try {
            client.deleteBucketPolicy(io.minio.DeleteBucketPolicyArgs.builder().bucket(bucket).build());
            logger.info("MinIO 桶匿名只读策略已移除（预签名模式）: {}", bucket);
        } catch (Exception e) {
            logger.info("MinIO 桶无可移除的匿名策略（首次启动正常）: {}", e.getMessage());
        }
    }

    @Override
    public String presignedPutUrl(String objectKey, String contentType) {
        ImStorageProperties.Minio cfg = properties.getMinio();
        try {
            String url = client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(cfg.getBucket())
                    .object(objectKey)
                    .expiry(cfg.getPresignExpirySeconds(), TimeUnit.SECONDS)
                    .build());
            return rewriteHost(url, cfg);
        } catch (Exception e) {
            logger.error("生成直传预签名 URL 失败: key={}, msg={}", objectKey, e.getMessage());
            return null;
        }
    }

    @Override
    public void put(String objectKey, MultipartFile file, String contentType) {
        try (InputStream in = file.getInputStream()) {
            put(objectKey, in, file.getSize(), contentType);
        } catch (Exception e) {
            if (e instanceof BusinessException be) {
                throw be;
            }
            logger.error("MinIO 上传失败: key={}, msg={}", objectKey, e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }
    }

    @Override
    public void put(String objectKey, InputStream in, long size, String contentType) {
        try {
            String ct = (contentType == null || contentType.isBlank())
                    ? "application/octet-stream" : contentType;
            client.putObject(PutObjectArgs.builder()
                    .bucket(properties.getMinio().getBucket())
                    .object(objectKey)
                    .stream(in, size, -1)
                    .contentType(ct)
                    .build());
        } catch (Exception e) {
            logger.error("MinIO 上传失败: key={}, msg={}", objectKey, e.getMessage(), e);
            throw new BusinessException("文件上传失败");
        }
    }

    @Override
    public InputStream get(String objectKey) {
        try {
            return client.getObject(GetObjectArgs.builder()
                    .bucket(properties.getMinio().getBucket())
                    .object(objectKey)
                    .build());
        } catch (ErrorResponseException e) {
            throw new BusinessException("文件不存在");
        } catch (Exception e) {
            logger.error("MinIO 下载失败: key={}, msg={}", objectKey, e.getMessage(), e);
            throw new BusinessException("文件读取失败");
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.getMinio().getBucket())
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            logger.warn("MinIO 删除失败: key={}, msg={}", objectKey, e.getMessage());
        }
    }

    @Override
    public boolean exists(String objectKey) {
        try {
            client.statObject(StatObjectArgs.builder()
                    .bucket(properties.getMinio().getBucket())
                    .object(objectKey)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String getUrl(String objectKey) {
        ImStorageProperties.Minio cfg = properties.getMinio();
        if ("presigned".equalsIgnoreCase(cfg.getUrlMode())) {
            return presignedUrl(objectKey, cfg);
        }
        String base = (cfg.getPublicEndpoint() == null || cfg.getPublicEndpoint().isBlank())
                ? cfg.getEndpoint() : cfg.getPublicEndpoint();
        base = (base != null && base.endsWith("/")) ? base.substring(0, base.length() - 1) : base;
        return base + "/" + cfg.getBucket() + "/" + encodeKey(objectKey);
    }

    /**
     * 预签名地址（urlMode=presigned 时使用，链接到期失效）
     */
    private String presignedUrl(String objectKey, ImStorageProperties.Minio cfg) {
        try {
            String url = client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(cfg.getBucket())
                    .object(objectKey)
                    .expiry(cfg.getPresignExpirySeconds(), TimeUnit.SECONDS)
                    .build());
            return rewriteHost(url, cfg);
        } catch (Exception e) {
            logger.error("MinIO 生成预签名 URL 失败: key={}, msg={}", objectKey, e.getMessage());
            return null;
        }
    }

    /**
     * 按路径段做 URL 编码（保留 / 分隔），避免中文或空格文件名拼出非法链接
     */
    private String encodeKey(String objectKey) {
        String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        StringBuilder sb = new StringBuilder();
        String[] segments = key.split("/");
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                sb.append('/');
            }
            sb.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return sb.toString();
    }

    @Override
    public String getLocalAbsolutePath(String objectKey) {
        return null;
    }

    @Override
    public boolean isLocal() {
        return false;
    }

    /**
     * 把预签名 URL 的 scheme://host:port 换成对外地址（浏览器可能无法直连 endpoint）
     */
    private String rewriteHost(String url, ImStorageProperties.Minio cfg) {
        String publicEndpoint = cfg.getPublicEndpoint();
        if (publicEndpoint == null || publicEndpoint.isBlank()) {
            return url;
        }
        String normalized = publicEndpoint.endsWith("/")
                ? publicEndpoint.substring(0, publicEndpoint.length() - 1) : publicEndpoint;
        int pathIdx = url.indexOf('/', url.indexOf("://") + 3);
        if (pathIdx < 0) {
            return url;
        }
        return normalized + url.substring(pathIdx);
    }
}
