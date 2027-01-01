package com.itxinfei.im.quartz.util;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import com.itxinfei.im.quartz.domain.SysJob;

/**
 * 定时任务处理（禁止并发执行）
 * 
 * @author itxinfei（心飞为你飞）
 *
 */
@DisallowConcurrentExecution
public class QuartzDisallowConcurrentExecution extends AbstractQuartzJob
{
    @Override
    protected void doExecute(JobExecutionContext context, SysJob sysJob) throws Exception
    {
        JobInvokeUtil.invokeMethod(sysJob);
    }
}
