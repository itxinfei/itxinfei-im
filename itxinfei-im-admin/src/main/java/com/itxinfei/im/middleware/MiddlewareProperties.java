package com.itxinfei.im.middleware;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 中间件连通性探测配置（前缀 im.middleware）
 *
 * <p>host 统一取部署机 192.168.20.88，probes 逐项声明端口与探测方式。
 * tcp 只看端口是否可连；http 会发一次 GET 并按状态码判定。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
@ConfigurationProperties(prefix = "im.middleware")
public class MiddlewareProperties {

    private String host = "192.168.20.88";

    private List<Probe> probes = new ArrayList<>();

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public List<Probe> getProbes() {
        return probes;
    }

    public void setProbes(List<Probe> probes) {
        this.probes = probes;
    }

    public static class Probe {

        private String name;
        /**
         * tcp / http
         */
        private String type = "tcp";
        private int port;
        private String path = "/";
        private String username;
        private String password;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
