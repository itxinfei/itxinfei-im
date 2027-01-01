package com.itxinfei.im.im.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest5_client.Rest5ClientTransport;
import co.elastic.clients.transport.rest5_client.low_level.Rest5Client;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Elasticsearch 客户端配置
 *
 * <p>仅在 {@code im.search.engine=es} 时创建客户端；其余情况搜索走 MySQL。
 * 客户端使用 Elasticsearch Java API Client 9.x 的 Rest5 传输层。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.search.engine", havingValue = "es")
public class ElasticsearchConfig {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchConfig.class);

    /**
     * 低层 HTTP 客户端（Elasticsearch 9.x 使用 Apache HttpClient 5）
     */
    @Bean(destroyMethod = "close")
    public Rest5Client imSearchRestClient(ImSearchProperties properties) {
        ImSearchProperties.Es cfg = properties.getEs();
        List<URI> uris = new ArrayList<>();
        for (String uri : cfg.getUris().split(",")) {
            if (!uri.isBlank()) {
                uris.add(URI.create(uri.trim()));
            }
        }
        Timeout connectTimeout = Timeout.ofMilliseconds(cfg.getConnectTimeoutMs());
        Timeout socketTimeout = Timeout.ofMilliseconds(cfg.getSocketTimeoutMs());

        Rest5Client client = Rest5Client.builder(uris)
                .setConnectionConfigCallback(cb -> cb.setConnectTimeout(connectTimeout))
                .setRequestConfigCallback(rb -> rb
                        .setConnectionRequestTimeout(connectTimeout)
                        .setResponseTimeout(socketTimeout))
                .build();
        log.info("Elasticsearch Rest5 客户端已初始化: {} 索引={}", uris, cfg.getIndexName());
        return client;
    }

    @Bean
    public ElasticsearchClient imSearchElasticsearchClient(Rest5Client imSearchRestClient) {
        ElasticsearchTransport transport = new Rest5ClientTransport(imSearchRestClient, new JacksonJsonpMapper());
        return new ElasticsearchClient(transport);
    }
}
