package com.itxinfei.xfim.job;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.search.ImMessageIndexService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 过期软删消息清理任务（xxl-job 调度）
 *
 * <p>清理「已软删且超过保留期」的消息：先删 ES 索引再删库记录，避免残留可检索的孤儿文档。
 * 任务参数为保留天数（不传默认 30），单次最多处理 {@value #MAX_BATCH} 批以防长任务。</p>
 *
 * @author itxinfei
 */
@Component
public class MessageCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(MessageCleanupJob.class);

    private static final int DEFAULT_RETAIN_DAYS = 30;

    private static final int BATCH_SIZE = 200;

    private static final int MAX_BATCH = 10;

    private final ImMessageMapper messageMapper;
    private final ImMessageIndexService indexService;
    private final org.springframework.beans.factory.ObjectProvider<com.itxinfei.xfim.im.fanout.ImMongoConfig.ImMessageArchiveService>
            archiveServiceProvider;

    public MessageCleanupJob(ImMessageMapper messageMapper, ImMessageIndexService indexService,
                             org.springframework.beans.factory.ObjectProvider<com.itxinfei.xfim.im.fanout.ImMongoConfig.ImMessageArchiveService>
                                     archiveServiceProvider) {
        this.messageMapper = messageMapper;
        this.indexService = indexService;
        this.archiveServiceProvider = archiveServiceProvider;
    }

    @XxlJob("messageCleanupJob")
    public void cleanup() {
        int retainDays = parseRetainDays(XxlJobHelper.getJobParam());
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retainDays);
        long deleted = 0L;

        for (int round = 0; round < MAX_BATCH; round++) {
            List<ImMessage> batch = messageMapper.selectList(Wrappers.<ImMessage>lambdaQuery()
                    .lt(ImMessage::getCreateTime, cutoff)
                    .eq(ImMessage::getIsDeleted, 1)
                    .orderByAsc(ImMessage::getId)
                    .last("limit " + BATCH_SIZE));
            if (batch.isEmpty()) {
                break;
            }
            // 先归档到 MongoDB，归档成功后再清理库与索引
            com.itxinfei.xfim.im.fanout.ImMongoConfig.ImMessageArchiveService archiveService =
                    archiveServiceProvider.getIfAvailable();
            if (archiveService != null) {
                int archived = (int) archiveService.archive(batch);
                XxlJobHelper.log("已归档 {} 条消息到 MongoDB", archived);
            } else {
                XxlJobHelper.log("MongoDB 未启用，跳过归档，仅清理");
            }

            for (ImMessage message : batch) {
                // 先删源数据再通知索引：此时索引侧拿不到消息，会做物理移除，
                // 若反过来，索引只会留下一条 deleted=true 的孤儿标记
                messageMapper.deleteById(message.getId());
                indexService.delete(message.getId());
                deleted++;
            }
            if (batch.size() < BATCH_SIZE) {
                break;
            }
        }

        String summary = "消息清理完成: 保留天数=" + retainDays + " 截止=" + cutoff + " 删除=" + deleted;
        XxlJobHelper.log(summary);
        log.info(summary);
    }

    private int parseRetainDays(String param) {
        if (param == null || param.isBlank()) {
            return DEFAULT_RETAIN_DAYS;
        }
        try {
            int days = Integer.parseInt(param.trim());
            return days > 0 ? days : DEFAULT_RETAIN_DAYS;
        } catch (NumberFormatException e) {
            XxlJobHelper.log("任务参数非法，回退默认 {} 天: {}", DEFAULT_RETAIN_DAYS, param);
            return DEFAULT_RETAIN_DAYS;
        }
    }
}
