package com.itxinfei.im.im.fanout;

import com.itxinfei.im.im.domain.ImMessage;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 消息多路分发：RabbitMQ 审计 / Kafka 指标 / Neo4j 关系 / InfluxDB 指标 / Qdrant 向量
 *
 * <p>事务提交后异步执行，任一路失败只告警，不阻塞消息发送。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class ImMessageFanout {

    private static final Logger log = LoggerFactory.getLogger(ImMessageFanout.class);

    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    private final ObjectProvider<AmqpTemplate> amqpProvider;
    private final ObjectProvider<KafkaProducer<String, String>> kafkaProvider;
    private final ObjectProvider<ImGraphSyncService> graphProvider;
    private final ImIntegrationProperties properties;

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    private final AtomicBoolean qdrantReady = new AtomicBoolean(false);

    public ImMessageFanout(ObjectProvider<AmqpTemplate> amqpProvider,
                           ObjectProvider<KafkaProducer<String, String>> kafkaProvider,
                           ObjectProvider<ImGraphSyncService> graphProvider,
                           ImIntegrationProperties properties) {
        this.amqpProvider = amqpProvider;
        this.kafkaProvider = kafkaProvider;
        this.graphProvider = graphProvider;
        this.properties = properties;
    }

    public void fanout(ImMessage message) {
        if (message == null || message.getId() == null) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            String event = buildEvent(message);
            try {
                sendRabbit(event);
                sendKafka(event);
                syncGraph(message);
                writeInflux(message);
                upsertQdrant(message);
            } catch (Throwable t) {
                log.error("消息分发异常: {}", t.toString(), t);
            }
        });
    }

    // ==================== RabbitMQ ====================

    private void sendRabbit(String event) {
        if (!properties.getRabbit().isEnabled()) {
            return;
        }
        try {
            AmqpTemplate template = amqpProvider.getIfAvailable();
            if (template != null) {
                template.convertAndSend(ImRabbitMqConfig.AUDIT_QUEUE, event);
            }
        } catch (Exception e) {
            log.warn("RabbitMQ 审计事件投递失败: {}", e.getMessage());
        }
    }

    // ==================== Kafka ====================

    private void sendKafka(String event) {
        if (!properties.getKafka().isEnabled()) {
            return;
        }
        KafkaProducer<String, String> producer = kafkaProvider.getIfAvailable();
        if (producer == null) {
            log.warn("Kafka 生产者不可用，跳过指标事件");
            return;
        }
        try {
            producer.send(new ProducerRecord<>(ImKafkaMessageListener.TOPIC, event), (metadata, ex) -> {
                if (ex != null) {
                    log.warn("Kafka 指标事件投递失败: {}", ex.toString());
                } else {
                    log.info("Kafka 指标事件已投递: partition={} offset={}", metadata.partition(), metadata.offset());
                }
            });
        } catch (Throwable e) {
            log.warn("Kafka 指标事件投递失败: {}", e.toString());
        }
    }

    // ==================== Neo4j ====================

    private void syncGraph(ImMessage message) {
        if (!properties.getNeo4j().isEnabled()) {
            return;
        }
        ImGraphSyncService service = graphProvider.getIfAvailable();
        if (service == null) {
            return;
        }
        service.syncMessage(message);
    }

    // ==================== InfluxDB ====================

    private void writeInflux(ImMessage message) {
        ImIntegrationProperties.Influx cfg = properties.getInflux();
        if (!cfg.isEnabled() || cfg.getUrl() == null || cfg.getUrl().isBlank()) {
            return;
        }
        try {
            String line = "im_message,conversation=" + message.getConversationId()
                    + ",type=" + (message.getMessageType() == null ? "UNKNOWN" : message.getMessageType())
                    + " messageId=" + message.getId() + "i "
                    + System.currentTimeMillis() + "000000";
            String url = cfg.getUrl() + "/api/v3/write_lp?db=" + cfg.getDatabase() + "&precision=ns";
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "text/plain; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(line, StandardCharsets.UTF_8));
            if (cfg.getToken() != null && !cfg.getToken().isBlank()) {
                builder.header("Authorization", "Bearer " + cfg.getToken());
            }
            HttpResponse<Void> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                log.warn("InfluxDB 指标写入失败: HTTP {}", response.statusCode());
            }
        } catch (Exception e) {
            log.warn("InfluxDB 指标写入失败: {}", e.getMessage());
        }
    }

    // ==================== Qdrant ====================

    private void upsertQdrant(ImMessage message) {
        ImIntegrationProperties.Qdrant cfg = properties.getQdrant();
        if (!cfg.isEnabled() || cfg.getUrl() == null || cfg.getUrl().isBlank()) {
            return;
        }
        try {
            ensureQdrantCollection(cfg);
            float[] vector = hashVector(message.getContent(), cfg.getDimension());
            String payload = "{\"messageId\":" + message.getId()
                    + ",\"conversationId\":" + message.getConversationId()
                    + ",\"senderId\":" + message.getSenderId()
                    + ",\"messageType\":\"" + message.getMessageType() + "\"}";
            StringBuilder body = new StringBuilder(256);
            body.append("{\"points\":[{\"id\":").append(message.getId())
                    .append(",\"vector\":[");
            for (int i = 0; i < vector.length; i++) {
                if (i > 0) {
                    body.append(',');
                }
                body.append(String.format("%.5f", vector[i]));
            }
            body.append("],\"payload\":").append(payload).append("}]}");

            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(cfg.getUrl() + "/collections/" + cfg.getCollection() + "/points?wait=false"))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                    .build();
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            log.warn("Qdrant 向量写入失败: {}", e.getMessage());
        }
    }

    private void ensureQdrantCollection(ImIntegrationProperties.Qdrant cfg) {
        if (!qdrantReady.compareAndSet(false, true)) {
            return;
        }
        try {
            String body = "{\"vectors\":{\"size\":" + cfg.getDimension() + ",\"distance\":\"Cosine\"}}";
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(cfg.getUrl() + "/collections/" + cfg.getCollection()))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Qdrant 集合就绪: {} -> {}", cfg.getCollection(), response.statusCode());
        } catch (Exception e) {
            log.warn("Qdrant 集合创建失败: {}", e.getMessage());
        }
    }

    /**
     * 轻量确定性哈希向量（无外部 embedding 服务时的兜底，语义能力有限）
     */
    private float[] hashVector(String text, int dimension) {
        float[] vector = new float[Math.max(8, dimension)];
        if (text != null) {
            int index = 0;
            for (int i = 0; i < text.length(); i++) {
                int slot = Math.floorMod(text.charAt(i) * 31 + index++, vector.length);
                vector[slot] += 1f;
            }
        }
        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        if (norm > 0) {
            float scale = (float) (1.0 / Math.sqrt(norm));
            for (int i = 0; i < vector.length; i++) {
                vector[i] *= scale;
            }
        }
        return vector;
    }

    private String buildEvent(ImMessage message) {
        return "{\"messageId\":" + message.getId()
                + ",\"conversationId\":" + message.getConversationId()
                + ",\"senderId\":" + message.getSenderId()
                + ",\"messageType\":\"" + message.getMessageType()
                + "\",\"createTime\":\"" + message.getCreateTime() + "\"}";
    }
}
