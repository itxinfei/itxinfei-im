package com.itxinfei.im.im.fanout;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Neo4j 驱动配置（社交关系图）
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.integration.neo4j.enabled", havingValue = "true", matchIfMissing = true)
public class ImGraphConfig {

    private static final Logger log = LoggerFactory.getLogger(ImGraphConfig.class);

    @Bean(destroyMethod = "close")
    public Driver imGraphDriver(ImIntegrationProperties properties) {
        ImIntegrationProperties.Neo4j cfg = properties.getNeo4j();
        Driver driver = GraphDatabase.driver(cfg.getUri(), AuthTokens.basic(cfg.getUsername(), cfg.getPassword()));
        log.info("Neo4j 驱动已初始化: {}", cfg.getUri());
        return driver;
    }
}
