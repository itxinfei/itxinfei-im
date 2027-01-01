package com.itxinfei.im.im.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 消息搜索配置（前缀 im.search）
 *
 * <p>engine=mysql 时走数据库 LIKE 检索；engine=es 时走 Elasticsearch 9.x，
 * 检索失败或缺配置自动降级回 MySQL。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@Component
@ConfigurationProperties(prefix = "im.search")
public class ImSearchProperties {

    /**
     * 搜索引擎：mysql / es
     */
    private String engine = "mysql";

    private Es es = new Es();

    @Data
    public static class Es {
        /**
         * 节点地址，多个用逗号分隔（当前只取第一个）
         */
        private String uris = "http://192.168.20.88:9200";
        /**
         * 消息索引名
         */
        private String indexName = "im_message";
        /**
         * 连接超时（毫秒）
         */
        private int connectTimeoutMs = 3000;
        /**
         * 读写超时（毫秒）
         */
        private int socketTimeoutMs = 10000;
        /**
         * 分片大小（重建索引时每批扫描条数）
         */
        private int rebuildBatchSize = 500;
    }
}
