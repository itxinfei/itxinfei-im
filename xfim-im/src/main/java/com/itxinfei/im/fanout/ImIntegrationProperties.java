package com.itxinfei.im.fanout;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 消息分发（多中间件）配置（前缀 im.integration）
 *
 * @author itxinfei
 */
@Data
@Component
@ConfigurationProperties(prefix = "im.integration")
public class ImIntegrationProperties {

    private Neo4j neo4j = new Neo4j();
    private Influx influx = new Influx();
    private Qdrant qdrant = new Qdrant();
    private Emqx emqx = new Emqx();
    private Mongo mongo = new Mongo();

    @Data
    public static class Mongo {
        private String uri = "mongodb://admin:123456@192.168.20.88:27017/xfim?authSource=admin";
        private String database = "xfim";
        private String collection = "im_message_archive";
    }

    @Data
    public static class Neo4j {
        private String uri = "bolt://192.168.20.88:7687";
        private String username = "neo4j";
        private String password = "itxinfei123";
        private boolean enabled = true;
    }

    @Data
    public static class Influx {
        private String url = "http://192.168.20.88:8181";
        private String database = "xfim";
        private String token = "";
        private boolean enabled = true;
    }

    @Data
    public static class Qdrant {
        private String url = "http://192.168.20.88:6333";
        private String collection = "im_message_vec";
        private int dimension = 64;
        private boolean enabled = true;
    }

    @Data
    public static class Emqx {
        private String url = "http://192.168.20.88:18083";
        private String apiKey = "";
        private String apiSecret = "";
        private boolean enabled = true;
    }
}
