package com.itxinfei.im.im.fanout;

import com.itxinfei.im.im.domain.ImMessage;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 社交关系图同步：把「用户参与会话」写入 Neo4j，供关系链路查询
 *
 * @author itxinfei（心飞为你飞）
 */
@Service
public class ImGraphSyncService {

    private static final Logger log = LoggerFactory.getLogger(ImGraphSyncService.class);

    private static final String MERGE_RELATION =
            "MERGE (u:User {id: $userId}) "
                    + "MERGE (c:Conversation {id: $conversationId}) "
                    + "MERGE (u)-[:ACTIVE_IN]->(c) "
                    + "SET c.lastActiveAt = datetime()";

    private final ObjectProvider<Driver> driverProvider;

    public ImGraphSyncService(ObjectProvider<Driver> driverProvider) {
        this.driverProvider = driverProvider;
    }

    /**
     * 记录发送者与会话的关系（失败只告警，不影响消息主流程）
     */
    public void syncMessage(ImMessage message) {
        Driver driver = driverProvider.getIfAvailable();
        if (driver == null || message == null || message.getSenderId() == null || message.getConversationId() == null) {
            return;
        }
        try (Session session = driver.session()) {
            session.run(MERGE_RELATION, Map.of(
                    "userId", message.getSenderId(),
                    "conversationId", message.getConversationId()));
        } catch (Exception e) {
            log.warn("Neo4j 关系同步失败: msgId={}, msg={}", message.getId(), e.getMessage());
        }
    }

    /**
     * 图数据规模概览
     */
    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<>();
        Driver driver = driverProvider.getIfAvailable();
        if (driver == null) {
            result.put("available", false);
            return result;
        }
        try (Session session = driver.session()) {
            result.put("available", true);
            result.put("users", count(session, "MATCH (u:User) RETURN count(u) AS c"));
            result.put("conversations", count(session, "MATCH (c:Conversation) RETURN count(c) AS c"));
            result.put("relations", count(session, "MATCH ()-[r:ACTIVE_IN]->() RETURN count(r) AS c"));
        } catch (Exception e) {
            result.put("available", false);
            result.put("error", e.getMessage());
        }
        return result;
    }

    private long count(Session session, String cypher) {
        Record record = session.run(cypher).single();
        return record.get("c").asLong();
    }
}
