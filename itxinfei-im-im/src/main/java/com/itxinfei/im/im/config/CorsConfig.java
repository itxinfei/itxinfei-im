package com.itxinfei.im.im.config;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * 跨域配置
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("#{'${cors.allowed-origins:http://localhost:3000,http://localhost:3001,http://127.0.0.1:3000,http://127.0.0.1:3001}'.split(',')}")
    private List<String> allowedOrigins;

    private static final String[] ALLOWED_HEADERS = {
            "Authorization", "Content-Type", "X-Requested-With",
            "X-CSRF-Token", "Accept", "Origin", "Cache-Control", "UserId"
    };

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD")
                .allowedHeaders(ALLOWED_HEADERS)
                .exposedHeaders(ALLOWED_HEADERS)
                .allowCredentials(true)
                .maxAge(3600);
    }
}