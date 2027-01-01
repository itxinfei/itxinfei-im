package com.itxinfei.im.im.fanout;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka 生产者配置
 *
 * <p>Boot 4.0.10 的自动配置会给 producer 注入
 * {@code sasl.oauthbearer.jwt.retriever.class=DefaultJwtRetriever}，而本地 kafka-clients
 * 中没有该类，发送时会抛 ConfigException。这里直接构建原生 KafkaProducer 绕过自动配置，
 * 消费端仍复用 Boot 的 @KafkaListener 容器。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.integration.kafka.enabled", havingValue = "true")
public class ImKafkaProducerConfig {

    @Bean(destroyMethod = "close")
    public KafkaProducer<String, String> imKafkaProducer(
            @Value("${spring.kafka.bootstrap-servers:192.168.20.88:9092}") String bootstrapServers) {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        config.put(ProducerConfig.ACKS_CONFIG, "1");
        config.put(ProducerConfig.RETRIES_CONFIG, 1);
        config.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 3000);
        config.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        config.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 5000);
        return new KafkaProducer<>(config);
    }
}
