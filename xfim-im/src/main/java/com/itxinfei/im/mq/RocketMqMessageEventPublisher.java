package com.itxinfei.im.mq;

import com.itxinfei.im.domain.ImMessage;
import org.apache.rocketmq.common.ServiceState;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * RocketMQ 消息事件发布器（oneway 投递，不阻塞事务后流程）
 *
 * @author itxinfei
 */
@Component
public class RocketMqMessageEventPublisher implements ImMessageEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RocketMqMessageEventPublisher.class);

    private final ObjectProvider<DefaultMQProducer> producerProvider;
    private final RocketMqProperties properties;

    public RocketMqMessageEventPublisher(ObjectProvider<DefaultMQProducer> producerProvider,
                                         RocketMqProperties properties) {
        this.producerProvider = producerProvider;
        this.properties = properties;
    }

    @Override
    public void publish(ImMessage message) {
        if (!properties.isEnabled() || message == null || message.getId() == null) {
            return;
        }
        DefaultMQProducer producer = producerProvider.getIfAvailable();
        if (producer == null) {
            return;
        }
        // 生产者启动失败时（如 NameServer 掉线）已降级关闭，直接跳过，避免每条消息都刷告警
        if (!ServiceState.RUNNING.equals(producer.getDefaultMQProducerImpl().getServiceState())) {
            return;
        }
        try {
            String tag = message.getMessageType() != null ? message.getMessageType() : "UNKNOWN";
            Message event = new Message(properties.getTopic(), tag, buildBody(message)
                    .getBytes(StandardCharsets.UTF_8));
            producer.sendOneway(event);
        } catch (Exception e) {
            log.warn("消息事件投递失败: msgId={}, msg={}", message.getId(), e.getMessage());
        }
    }

    private String buildBody(ImMessage message) {
        StringBuilder sb = new StringBuilder(128);
        sb.append("{\"messageId\":").append(message.getId())
                .append(",\"conversationId\":").append(message.getConversationId())
                .append(",\"senderId\":").append(message.getSenderId())
                .append(",\"messageType\":\"").append(message.getMessageType())
                .append("\",\"createTime\":\"").append(message.getCreateTime())
                .append("\"}");
        return sb.toString();
    }
}
