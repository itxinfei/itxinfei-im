package com.itxinfei.im;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

/**
 * 启动程序
 * 
 * @author itxinfei（心飞为你飞）
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class ImApplication
{
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ImApplication.class);

    public static void main(String[] args)
    {
        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(ImApplication.class, args);
        log.info("(♥◠‿◠)ﾉﾞ  心飞IM启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
