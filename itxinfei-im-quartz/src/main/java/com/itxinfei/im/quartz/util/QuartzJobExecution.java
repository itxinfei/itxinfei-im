package com.itxinfei.im.quartz.util;

import org.quartz.JobExecutionContext;
import com.itxinfei.im.quartz.domain.SysJob;

/**
 * 定时任务处理（允许并发执行）
 * 
 * @author itxinfei（心飞为你飞）
 *
 */
public class QuartzJobExecution extends AbstractQuartzJob
{
    @Override
    protected void doExecute(JobExecutionContext context, SysJob sysJob) throws Exception
    {
        JobInvokeUtil.invokeMethod(sysJob);
    }
}
