package com.itxinfei.im.im.fanout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka 消息指标事件消费（topic itxinfei-im-message-metrics）
 *
 * <p>默认关闭，需 {@code im.integration.kafka.enabled=true} 才生效。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
@ConditionalOnProperty(name = "im.integration.kafka.enabled", havingValue = "true")
public class ImKafkaMessageListener {

    private static final Logger log = LoggerFactory.getLogger(ImKafkaMessageListener.class);

    /**
     * 消息指标主题：每条消息一条事件，供离线分析/监控消费
     */
    public static final String TOPIC = "itxinfei-im-message-metrics";

    @KafkaListener(topics = TOPIC, groupId = "itxinfei-im-message-metrics")
    public void onEvent(String body) {
        log.info("Kafka 指标事件: {}", body);
    }
}
