package com.itxinfei.im.common.enums;

/**
 * 限流类型
 *
 * @author itxinfei（心飞为你飞）
 */

public enum LimitType
{
    /**
     * 默认策略全局限流
     */
    DEFAULT,

    /**
     * 根据请求者IP进行限流
     */
    IP
}
