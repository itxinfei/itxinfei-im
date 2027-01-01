package com.itxinfei.im.im.config;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.text.SimpleDateFormat;

/**
 * Jackson JSON 配置
 * 基于 Jackson 3（tools.jackson），配置全局 JsonMapper：
 * - 日期时间使用 ISO-8601 字符串（JSR310 内置支持）
 * - java.util.Date 使用指定格式
 * - 空对象序列化不报错
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return JsonMapper.builder()
                // 禁用空对象序列化报错
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                // 设置 java.util.Date 的默认格式
                .defaultDateFormat(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"))
                .build();
    }
}
