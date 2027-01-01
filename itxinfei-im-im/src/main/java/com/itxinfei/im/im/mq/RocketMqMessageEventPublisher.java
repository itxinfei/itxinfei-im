package com.itxinfei.im.im.mq;

import com.itxinfei.im.im.domain.ImMessage;
import org.apache.rocketmq.common.ServiceState;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * RocketMQ 消息事件发布器（单线程异步投递，不阻塞消息发送）
 *
 * <p>oneway 只是不等 broker 回执，NameServer / broker 不可达时仍会在调用线程里卡住解析路由。
 * 所以这里把实际投递丢给一个有界单线程队列：消息接口只负责入队，RocketMQ 掉线不再拖慢 IM 主链路。
 * 投递失败后 60 秒内直接跳过，避免 broker 长时间不可用时每个事件都白等一次超时。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class RocketMqMessageEventPublisher implements ImMessageEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RocketMqMessageEventPublisher.class);

    private static final int QUEUE_CAPACITY = 1024;

    /** 失败后的冷却时间：这段时间内新事件直接丢弃，不再排队等超时 */
    private static final long FAILURE_COOLDOWN_MS = TimeUnit.SECONDS.toMillis(60);

    private final ObjectProvider<DefaultMQProducer> producerProvider;
    private final RocketMqProperties properties;

    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(QUEUE_CAPACITY),
            runnable -> {
                Thread thread = new Thread(runnable, "im-mq-event-publisher");
                thread.setDaemon(true);
                return thread;
            });

    private final AtomicLong droppedEvents = new AtomicLong();

    /** 冷却截止时间戳；只在投递线程写，其它线程读 */
    private volatile long nextAttemptAt = 0L;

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
        if (System.currentTimeMillis() < nextAttemptAt) {
            droppedEvents.incrementAndGet();
            return;
        }

        Long msgId = message.getId();
        String tag = message.getMessageType() != null ? message.getMessageType() : "UNKNOWN";
        // 在请求线程里把事件体拼好，入队后不再碰可能被后续逻辑修改的实体
        Message event = new Message(properties.getTopic(), tag,
                buildBody(message).getBytes(StandardCharsets.UTF_8));
        try {
            executor.execute(() -> deliver(producer, event, msgId));
        } catch (RejectedExecutionException e) {
            droppedEvents.incrementAndGet();
            log.warn("消息事件队列已满，丢弃事件: msgId={}", msgId);
        }
    }

    private void deliver(DefaultMQProducer producer, Message event, Long msgId) {
        // 队列里可能积压了失败前的多条事件，真正发之前再判一次冷却
        if (System.currentTimeMillis() < nextAttemptAt) {
            droppedEvents.incrementAndGet();
            return;
        }
        try {
            producer.sendOneway(event);
            if (nextAttemptAt > 0) {
                nextAttemptAt = 0L;
                log.info("RocketMQ 消息事件投递恢复，冷却前丢弃 {} 条", droppedEvents.getAndSet(0));
            }
        } catch (Exception e) {
            nextAttemptAt = System.currentTimeMillis() + FAILURE_COOLDOWN_MS;
            log.warn("消息事件投递失败，{} 秒内跳过后续事件: msgId={}, msg={}",
                    TimeUnit.MILLISECONDS.toSeconds(FAILURE_COOLDOWN_MS), msgId, e.getMessage());
        }
    }

    @jakarta.annotation.PreDestroy
    public void destroy() {
        executor.shutdownNow();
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
