package com.itxinfei.im.mq;

import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.exception.MQClientException;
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
 * @author itxinfei
 */
@Configuration
@ConditionalOnProperty(name = "im.mq.rocketmq.enabled", havingValue = "true", matchIfMissing = true)
public class RocketMqConfig {

    private static final Logger log = LoggerFactory.getLogger(RocketMqConfig.class);

    @Bean(destroyMethod = "shutdown")
    public DefaultMQProducer imMessageEventProducer(RocketMqProperties properties) throws MQClientException {
        DefaultMQProducer producer = new DefaultMQProducer(properties.getProducerGroup());
        producer.setNamesrvAddr(properties.getNameServer());
        producer.setSendMsgTimeout(5000);
        // broker 的 VIP 端口 10909 未对外映射，统一走普通通道
        producer.setVipChannelEnabled(false);
        producer.start();
        log.info("RocketMQ 生产者已启动: namesrv={} group={}", properties.getNameServer(), properties.getProducerGroup());
        return producer;
    }

    @Bean(destroyMethod = "shutdown")
    public DefaultMQPushConsumer imMessageEventConsumer(RocketMqProperties properties,
                                                        RocketMqMessageEventListener listener) throws MQClientException {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(properties.getConsumerGroup());
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.setVipChannelEnabled(false);
        consumer.subscribe(properties.getTopic(), "*");
        consumer.registerMessageListener(listener);
        consumer.start();
        log.info("RocketMQ 消费者已启动: namesrv={} group={} topic={}",
                properties.getNameServer(), properties.getConsumerGroup(), properties.getTopic());
        return consumer;
    }
}
