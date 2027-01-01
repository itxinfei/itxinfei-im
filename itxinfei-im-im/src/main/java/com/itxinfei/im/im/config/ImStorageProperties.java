package com.itxinfei.im.im.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 对象存储配置（前缀 file.storage）
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@Component
@ConfigurationProperties(prefix = "file.storage")
public class ImStorageProperties {

    /**
     * 存储类型：local / minio
     */
    private String type = "local";

    private Minio minio = new Minio();

    @Data
    public static class Minio {
        /**
         * 服务端访问地址，如 http://192.168.20.88:9000
         */
        private String endpoint = "http://127.0.0.1:9000";
        private String accessKey;
        private String secretKey;
        /**
         * 存储桶，启动时不存在会自动创建
         */
        private String bucket = "itxinfei-im";
        /**
         * 对外（浏览器/客户端）访问地址，为空则复用 endpoint
         */
        private String publicEndpoint;
        /**
         * 预签名有效期（秒），默认 7 天
         */
        private int presignExpirySeconds = 604800;
        /**
         * 对外链接模式：
         * direct —— 直连地址 publicEndpoint/bucket/key，需桶开启匿名只读（默认，链接永久有效）
         * presigned —— 预签名地址，有有效期（presignExpirySeconds）
         */
        private String urlMode = "direct";
        /**
         * 是否自动给桶设置匿名只读策略（urlMode=direct 时需要）
         */
        private boolean anonymousReadPolicy = true;
    }
}
