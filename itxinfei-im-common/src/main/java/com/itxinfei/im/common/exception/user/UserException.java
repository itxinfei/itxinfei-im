package com.itxinfei.im.common.exception.user;

import com.itxinfei.im.common.exception.base.BaseException;

/**
 * 用户信息异常类
 * 
 * @author itxinfei（心飞为你飞）
 */
public class UserException extends BaseException
{
    private static final long serialVersionUID = 1L;

    public UserException(String code, Object[] args)
    {
        super("user", code, args, null);
    }
}
