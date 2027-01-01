package com.itxinfei.im.middleware;

import com.itxinfei.im.im.common.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 中间件健康检查接口（运维用）
 *
 * <p>一次性探测 192.168.20.88 上全部中间件的连通性，便于部署后核对。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@RestController
@RequestMapping("/api/admin/middleware")
@PreAuthorize("hasAuthority('*:*:*')")
public class MiddlewareHealthController {

    private final MiddlewareHealthService healthService;

    public MiddlewareHealthController(MiddlewareHealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health")
    public Result<List<Map<String, Object>>> health() {
        return Result.success(healthService.checkAll());
    }
}
