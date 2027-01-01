package com.itxinfei.im.common.exception.file;

import com.itxinfei.im.common.exception.base.BaseException;

/**
 * 文件信息异常类
 * 
 * @author itxinfei（心飞为你飞）
 */
public class FileException extends BaseException
{
    private static final long serialVersionUID = 1L;

    public FileException(String code, Object[] args)
    {
        super("file", code, args, null);
    }

}
