package com.itxinfei.im.im.mq;

import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ 生产者/消费者配置
 *
 * <p>仅当 {@code im.mq.rocketmq.enabled=true} 时创建；NameServer 指向 192.168.20.88:9876。
 * 消费者订阅 {@code im.mq.rocketmq.topic} 的全部 tag。</p>
 *
 * <p>启动失败（NameServer 未就绪、容器被 OOM kill 等）只降级为告警，不让整个 IM 服务起不来：
 * 消息事件本身是可选的旁路能力，不能反噬主链路。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.mq.rocketmq.enabled", havingValue = "true", matchIfMissing = true)
public class RocketMqConfig {

    private static final Logger log = LoggerFactory.getLogger(RocketMqConfig.class);

    @Bean(destroyMethod = "shutdown")
    public DefaultMQProducer imMessageEventProducer(RocketMqProperties properties) {
        DefaultMQProducer producer = new DefaultMQProducer(properties.getProducerGroup());
        producer.setNamesrvAddr(properties.getNameServer());
        producer.setSendMsgTimeout(5000);
        // broker 的 VIP 端口 10909 未对外映射，统一走普通通道
        producer.setVipChannelEnabled(false);
        try {
            producer.start();
            log.info("RocketMQ 生产者已启动: namesrv={} group={}", properties.getNameServer(), properties.getProducerGroup());
        } catch (Exception e) {
            log.warn("RocketMQ 生产者启动失败，消息事件投递降级为空操作（不影响 IM 主流程）: namesrv={}, 原因={}",
                    properties.getNameServer(), e.getMessage());
            shutdownQuietly(producer);
        }
        return producer;
    }

    @Bean(destroyMethod = "shutdown")
    public DefaultMQPushConsumer imMessageEventConsumer(RocketMqProperties properties,
                                                        RocketMqMessageEventListener listener) {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(properties.getConsumerGroup());
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.setVipChannelEnabled(false);
        consumer.registerMessageListener(listener);
        try {
            consumer.subscribe(properties.getTopic(), "*");
            consumer.start();
            log.info("RocketMQ 消费者已启动: namesrv={} group={} topic={}",
                    properties.getNameServer(), properties.getConsumerGroup(), properties.getTopic());
        } catch (Exception e) {
            log.warn("RocketMQ 消费者启动失败，消息事件消费降级（不影响 IM 主流程）: namesrv={} topic={}, 原因={}",
                    properties.getNameServer(), properties.getTopic(), e.getMessage());
            shutdownQuietly(consumer);
        }
        return consumer;
    }

    private void shutdownQuietly(DefaultMQProducer producer) {
        try {
            producer.shutdown();
        } catch (Exception ignore) {
            // 启动阶段失败后的清理，忽略二次异常
        }
    }

    private void shutdownQuietly(DefaultMQPushConsumer consumer) {
        try {
            consumer.shutdown();
        } catch (Exception ignore) {
            // 启动阶段失败后的清理，忽略二次异常
        }
    }
}
