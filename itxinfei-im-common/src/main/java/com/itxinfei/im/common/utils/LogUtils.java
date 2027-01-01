package com.itxinfei.im.common.utils;

/**
 * 处理并记录日志文件
 * 
 * @author itxinfei（心飞为你飞）
 */
public class LogUtils
{
    public static String getBlock(Object msg)
    {
        if (msg == null)
        {
            msg = "";
        }
        return "[" + msg.toString() + "]";
    }
}
