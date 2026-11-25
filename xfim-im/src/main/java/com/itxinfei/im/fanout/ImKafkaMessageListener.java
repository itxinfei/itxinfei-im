package com.itxinfei.im.fanout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka 消息指标事件消费（topic xfim-message-metrics）
 *
 * @author itxinfei
 */
@Component
public class ImKafkaMessageListener {

    private static final Logger log = LoggerFactory.getLogger(ImKafkaMessageListener.class);

    /**
     * 消息指标主题：每条消息一条事件，供离线分析/监控消费
     */
    public static final String TOPIC = "xfim-message-metrics";

    @KafkaListener(topics = TOPIC, groupId = "xfim-message-metrics")
    public void onEvent(String body) {
        log.info("Kafka 指标事件: {}", body);
    }
}
