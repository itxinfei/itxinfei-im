package com.itxinfei.im.middleware;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 中间件连通性探测服务（TCP 探活 / HTTP 探活，并发执行）
 *
 * @author itxinfei（心飞为你飞）
 */
@Service
public class MiddlewareHealthService {

    private static final Logger log = LoggerFactory.getLogger(MiddlewareHealthService.class);

    private static final int CONNECT_TIMEOUT_MS = 1500;

    private static final Duration REQUEST_TIMEOUT = Duration.ofMillis(1500);

    private final MiddlewareProperties properties;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT)
            .build();

    public MiddlewareHealthService(MiddlewareProperties properties) {
        this.properties = properties;
    }

    /**
     * 探测全部中间件，结果按配置顺序返回
     */
    public List<Map<String, Object>> checkAll() {
        List<CompletableFuture<Map<String, Object>>> futures = new ArrayList<>();
        for (MiddlewareProperties.Probe probe : properties.getProbes()) {
            futures.add(CompletableFuture.supplyAsync(() -> probe(probe)));
        }
        List<Map<String, Object>> results = new ArrayList<>(futures.size());
        for (CompletableFuture<Map<String, Object>> future : futures) {
            results.add(future.join());
        }
        long up = results.stream().filter(r -> Boolean.TRUE.equals(r.get("up"))).count();
        log.info("中间件探测完成: 共 {} 项，可用 {} 项", results.size(), up);
        return results;
    }

    private Map<String, Object> probe(MiddlewareProperties.Probe probe) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", probe.getName());
        result.put("type", probe.getType());
        String address = properties.getHost() + ":" + probe.getPort();
        long start = System.currentTimeMillis();
        boolean up;
        String detail;

        if ("http".equalsIgnoreCase(probe.getType())) {
            address = address + probe.getPath();
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://" + address))
                    .timeout(REQUEST_TIMEOUT)
                    .GET();
            if (probe.getUsername() != null && !probe.getUsername().isEmpty()) {
                String basic = Base64.getEncoder().encodeToString(
                        (probe.getUsername() + ":" + (probe.getPassword() == null ? "" : probe.getPassword()))
                                .getBytes(StandardCharsets.UTF_8));
                builder.header("Authorization", "Basic " + basic);
            }
            try {
                HttpResponse<String> response = httpClient.send(builder.build(),
                        HttpResponse.BodyHandlers.ofString());
                up = response.statusCode() < 500;
                detail = "HTTP " + response.statusCode();
            } catch (Exception e) {
                up = false;
                detail = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
        } else {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(properties.getHost(), probe.getPort()), CONNECT_TIMEOUT_MS);
                up = true;
                detail = "TCP 连接成功";
            } catch (Exception e) {
                up = false;
                detail = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
        }

        result.put("address", address);
        result.put("up", up);
        result.put("latencyMs", System.currentTimeMillis() - start);
        result.put("detail", detail);
        return result;
    }
}
