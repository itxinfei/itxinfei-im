package com.itxinfei.im.im.mq;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 配置（前缀 im.mq.rocketmq）
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
@Component
@ConfigurationProperties(prefix = "im.mq.rocketmq")
public class RocketMqProperties {

    /**
     * 是否启用（本地无 broker 时可关掉，事件发布退化为空操作）
     */
    private boolean enabled = true;

    /**
     * NameServer 地址，多个用分号分隔
     */
    private String nameServer = "192.168.20.88:9876";

    /**
     * 生产者组
     */
    private String producerGroup = "itxinfei-im-message-producer";

    /**
     * 消费者组
     */
    private String consumerGroup = "itxinfei-im-message-consumer";

    /**
     * 消息事件主题
     */
    private String topic = "itxinfei-im-message-event";
}
