package com.itxinfei.im.im.fanout;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 消息分发（多中间件）配置（前缀 im.integration）
 *
 * <p>所有通道默认关闭，只在确认需要时逐个开启；关闭时不影响消息发送主流程。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@Component
@ConfigurationProperties(prefix = "im.integration")
public class ImIntegrationProperties {

    private Rabbit rabbit = new Rabbit();
    private Kafka kafka = new Kafka();
    private Neo4j neo4j = new Neo4j();
    private Influx influx = new Influx();
    private Qdrant qdrant = new Qdrant();
    private Emqx emqx = new Emqx();
    private Mongo mongo = new Mongo();

    @Data
    public static class Rabbit {
        private boolean enabled = false;
    }

    @Data
    public static class Kafka {
        private boolean enabled = false;
    }

    @Data
    public static class Mongo {
        private String uri = "mongodb://admin:123456@192.168.20.88:27017/itxinfei-im?authSource=admin";
        private String database = "itxinfei-im";
        private String collection = "im_message_archive";
        private boolean enabled = false;
    }

    @Data
    public static class Neo4j {
        private String uri = "bolt://192.168.20.88:7687";
        private String username = "neo4j";
        private String password = "itxinfei123";
        private boolean enabled = false;
    }

    @Data
    public static class Influx {
        private String url = "http://192.168.20.88:8181";
        private String database = "itxinfei-im";
        private String token = "";
        private boolean enabled = false;
    }

    @Data
    public static class Qdrant {
        private String url = "http://192.168.20.88:6333";
        private String collection = "im_message_vec";
        private int dimension = 64;
        private boolean enabled = false;
    }

    @Data
    public static class Emqx {
        private String url = "http://192.168.20.88:18083";
        private String apiKey = "";
        private String apiSecret = "";
        private boolean enabled = false;
    }
}
