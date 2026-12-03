package com.itxinfei.xfim.im.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.domain.ImFileChunkUpload;
import com.itxinfei.xfim.im.mapper.ImFileChunkUploadMapper;
import com.itxinfei.xfim.im.service.ImObjectStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 过期分片上传任务清理
 *
 * <p>直传分片是独立对象（chunks/{uploadId}/part_{n}），任务过期后没人回收会一直占桶空间。
 * 这里按 expire_time 判定，先删桶内分片再删任务记录；已完成任务不受影响。</p>
 *
 * @author itxinfei
 */
@Component
public class ImFileChunkCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(ImFileChunkCleanupTask.class);

    /** 直传分片的临时对象键前缀，需与上传服务的生成规则保持一致 */
    private static final String CHUNK_OBJECT_PREFIX = "chunks/";

    @Autowired
    private ImFileChunkUploadMapper chunkUploadMapper;

    @Autowired
    private ImObjectStorageService objectStorage;

    /**
     * 每日凌晨 3 点清理过期未完成的分片上传任务
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupExpiredChunkUploads() {
        List<ImFileChunkUpload> expired;
        try {
            expired = chunkUploadMapper.selectList(new LambdaQueryWrapper<ImFileChunkUpload>()
                    .ne(ImFileChunkUpload::getStatus, SystemConstants.STATUS_COMPLETED)
                    .lt(ImFileChunkUpload::getExpireTime, LocalDateTime.now()));
        } catch (Exception e) {
            log.error("查询过期分片任务失败: {}", e.getMessage(), e);
            return;
        }
        if (expired == null || expired.isEmpty()) {
            log.debug("无过期的分片上传任务");
            return;
        }

        int cleaned = 0;
        for (ImFileChunkUpload task : expired) {
            try {
                int total = task.getTotalChunks() == null ? 0 : task.getTotalChunks();
                for (int i = 1; i <= total; i++) {
                    objectStorage.delete(CHUNK_OBJECT_PREFIX + task.getUploadId() + "/part_" + i);
                }
                chunkUploadMapper.deleteById(task.getId());
                cleaned++;
            } catch (Exception e) {
                // 单个任务失败不影响其余任务，下次调度会重试
                log.warn("清理过期分片任务失败: uploadId={}, msg={}", task.getUploadId(), e.getMessage());
            }
        }
        log.info("过期分片任务清理完成: 候选={}, 已清理={}", expired.size(), cleaned);
    }

    /**
     * 启动时先清一次，避免历史残留分片一直占空间（失败只告警，不影响启动）
     */
    @EventListener(ApplicationReadyEvent.class)
    public void cleanupOnStartup() {
        try {
            cleanupExpiredChunkUploads();
        } catch (Exception e) {
            log.warn("启动时清理过期分片任务失败: {}", e.getMessage());
        }
    }
}
