package com.itxinfei.xfim.im.mq;

import com.itxinfei.xfim.im.domain.ImMessage;

/**
 * 消息事件发布器
 *
 * <p>在消息落库事务提交后调用，用于把「一条消息已产生」这件事投递到消息队列，
 * 供离线推送、多实例广播、审计等下游异步消费。实现方应为非阻塞投递，失败只告警。</p>
 *
 * @author itxinfei
 */
public interface ImMessageEventPublisher {

    void publish(ImMessage message);
}
