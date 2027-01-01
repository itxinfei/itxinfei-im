package com.itxinfei.im.common.exception.user;

/**
 * 验证码错误异常类
 * 
 * @author itxinfei（心飞为你飞）
 */
public class CaptchaException extends UserException
{
    private static final long serialVersionUID = 1L;

    public CaptchaException()
    {
        super("user.jcaptcha.error", null);
    }
}
