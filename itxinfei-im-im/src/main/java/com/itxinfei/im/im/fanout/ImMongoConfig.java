package com.itxinfei.im.im.fanout;

import com.itxinfei.im.im.domain.ImMessage;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB 配置与归档服务（8.2.12，192.168.20.88:27017）
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
@ConditionalOnProperty(name = "im.integration.mongo.enabled", havingValue = "true")
public class ImMongoConfig {

    private static final Logger log = LoggerFactory.getLogger(ImMongoConfig.class);

    @Bean(destroyMethod = "close")
    public MongoClient imMongoClient(ImIntegrationProperties properties) {
        MongoClient client = MongoClients.create(properties.getMongo().getUri());
        log.info("MongoDB 客户端已初始化: 数据库={}", properties.getMongo().getDatabase());
        return client;
    }

    @Bean
    public ImMessageArchiveService imMessageArchiveService(MongoClient mongoClient,
                                                           ImIntegrationProperties properties) {
        ImIntegrationProperties.Mongo cfg = properties.getMongo();
        MongoCollection<Document> collection = mongoClient.getDatabase(cfg.getDatabase())
                .getCollection(cfg.getCollection());
        return new ImMessageArchiveService(collection);
    }

    /**
     * 消息归档服务：把待清理消息整批写入 MongoDB
     */
    public static class ImMessageArchiveService {

        private final MongoCollection<Document> collection;

        public ImMessageArchiveService(MongoCollection<Document> collection) {
            this.collection = collection;
        }

        public long archive(List<ImMessage> batch) {
            List<Document> documents = new ArrayList<>(batch.size());
            for (ImMessage message : batch) {
                documents.add(new Document("_id", message.getId())
                        .append("conversationId", message.getConversationId())
                        .append("senderId", message.getSenderId())
                        .append("messageType", message.getMessageType())
                        .append("content", message.getContent())
                        .append("fileName", message.getFileName())
                        .append("createTime", message.getCreateTime() == null ? null : message.getCreateTime().toString())
                        .append("archivedAt", LocalDateTime.now().toString()));
            }
            if (documents.isEmpty()) {
                return 0;
            }
            collection.insertMany(documents);
            return documents.size();
        }

        public long count() {
            return collection.countDocuments();
        }
    }
}
