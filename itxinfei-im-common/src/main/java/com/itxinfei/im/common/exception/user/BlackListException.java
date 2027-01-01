package com.itxinfei.im.common.exception.user;

/**
 * 黑名单IP异常类
 * 
 * @author itxinfei（心飞为你飞）
 */
public class BlackListException extends UserException
{
    private static final long serialVersionUID = 1L;

    public BlackListException()
    {
        super("login.blocked", null);
    }
}
