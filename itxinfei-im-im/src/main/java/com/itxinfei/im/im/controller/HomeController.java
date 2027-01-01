package com.itxinfei.im.im.controller;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.itxinfei.im.im.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 首页控制器
 * 提供系统首页信息展示
 *
 * @author itxinfei（心飞为你飞）
 */

@RestController
@RequestMapping("/")
public class HomeController {

    @Value("${spring.application.name:itxinfei-im-api}")
    private String applicationName;

    @Value("${app.env:prod}")
    private String environment;

    @Value("${app.security.enabled:true}")
    private Boolean securityEnabled;

    /**
     * 获取系统首页信息
     * 返回系统基本信息、环境配置等
     *
     * @return 系统首页信息
     */
    
    @GetMapping
    public Result<Map<String, Object>> getHomeInfo() {
        Map<String, Object> homeInfo = new HashMap<>();
        
        homeInfo.put("applicationName", applicationName);
        homeInfo.put("environment", environment);
        homeInfo.put("securityEnabled", securityEnabled);
        homeInfo.put("description", "心飞 IM 即时通讯系统");
        homeInfo.put("version", "1.0.0");
        homeInfo.put("author", "itxinfei");
        
        return Result.success(homeInfo);
    }

    /**
     * 健康检查接口
     * 用于系统健康状态检查
     *
     * @return 健康状态
     */
    
    @GetMapping("/health")
    public Result<Map<String, String>> healthCheck() {
        Map<String, String> healthInfo = new HashMap<>();
        healthInfo.put("status", "UP");
        healthInfo.put("application", applicationName);
        healthInfo.put("environment", environment);
        
        return Result.success(healthInfo);
    }
}

