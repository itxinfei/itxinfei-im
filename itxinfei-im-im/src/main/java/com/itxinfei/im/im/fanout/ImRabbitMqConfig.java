package com.itxinfei.im.im.fanout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 消息审计队列（broker 4.4.1，192.168.20.88:5672）
 *
 * <p>默认关闭，需 {@code im.integration.rabbit.enabled=true} 才生效。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.integration.rabbit.enabled", havingValue = "true")
public class ImRabbitMqConfig {

    private static final Logger log = LoggerFactory.getLogger(ImRabbitMqConfig.class);

    /**
     * 消息审计队列：每条消息发送后入队，供审计/离线补偿消费
     */
    public static final String AUDIT_QUEUE = "itxinfei-im.message.audit";

    @Bean
    public Queue imMessageAuditQueue() {
        return QueueBuilder.durable(AUDIT_QUEUE).build();
    }

    @RabbitListener(queues = AUDIT_QUEUE)
    public void onAudit(String body) {
        log.info("RabbitMQ 审计事件: {}", body);
    }
}
