package com.itxinfei.im.common.exception.file;

/**
 * 文件名大小限制异常类
 * 
 * @author itxinfei（心飞为你飞）
 */
public class FileSizeLimitExceededException extends FileException
{
    private static final long serialVersionUID = 1L;

    public FileSizeLimitExceededException(long defaultMaxSize)
    {
        super("upload.exceed.maxSize", new Object[] { defaultMaxSize });
    }
}
