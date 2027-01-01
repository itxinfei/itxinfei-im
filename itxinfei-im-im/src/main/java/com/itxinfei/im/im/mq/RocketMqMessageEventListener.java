package com.itxinfei.im.im.mq;

import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

/**
 * 消息事件消费者：记录每条消息事件并累计计数（供离线推送/多实例广播扩展）
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class RocketMqMessageEventListener implements MessageListenerConcurrently {

    private static final Logger log = LoggerFactory.getLogger(RocketMqMessageEventListener.class);

    private final LongAdder receivedCount = new LongAdder();

    @Override
    public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> messages, ConsumeConcurrentlyContext context) {
        for (MessageExt message : messages) {
            receivedCount.increment();
            log.info("收到消息事件: topic={} tag={} msgId={} body={}", message.getTopic(), message.getTags(),
                    message.getMsgId(), new String(message.getBody(), StandardCharsets.UTF_8));
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    /**
     * 已消费事件数（观测用）
     */
    public long receivedCount() {
        return receivedCount.sum();
    }
}
