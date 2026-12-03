package com.itxinfei.xfim.im.service.impl;

import tools.jackson.databind.ObjectMapper;
import com.itxinfei.xfim.im.constant.SystemConstants;
import com.itxinfei.xfim.im.exception.BusinessException;
import com.itxinfei.xfim.im.domain.ImBackup;
import com.itxinfei.xfim.im.domain.ImConversationMember;
import com.itxinfei.xfim.im.domain.ImMessage;
import com.itxinfei.xfim.common.core.domain.entity.SysUser;
import com.itxinfei.xfim.im.mapper.ImBackupMapper;
import com.itxinfei.xfim.im.mapper.ImConversationMemberMapper;
import com.itxinfei.xfim.im.mapper.ImMessageMapper;
import com.itxinfei.xfim.im.mapper.ImSysUserMapper;
import com.itxinfei.xfim.im.service.ImBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * 数据备份服务实现
 * 使用数据库表存储备份记录，文件系统存储备份文件
 *
 * @author itxinfei
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ImBackupServiceImpl implements ImBackupService {

    private static final Logger logger = LoggerFactory.getLogger(ImBackupServiceImpl.class);

    @Autowired
    private ImBackupMapper imBackupMapper;

    @Autowired
    private ImSysUserMapper imUserMapper;

    @Autowired
    private ImMessageMapper imMessageMapper;

    @Autowired
    private ImConversationMemberMapper imConversationMemberMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${backup.path:/tmp/im-backup}")
    private String backupPath;

    @Value("${spring.datasource.url:jdbc:mysql://localhost:3306/ruoyi-im}")
    private String datasourceUrl;

    @Value("${spring.datasource.username:root}")
    private String datasourceUsername;

    /**
     * 数据库密码 - 通过环境变量或安全配置获取
     * 警告: 避免在日志中打印此值
     */
    @Value("${spring.datasource.password:}")
    private String datasourcePassword;

    @Autowired
    @Qualifier("backupExecutor")
    private Executor backupExecutor;

    @Override
    public List<Map<String, Object>> getBackupList() {
        List<ImBackup> backups = imBackupMapper.selectAllOrderByCreateTime();
        List<Map<String, Object>> result = new ArrayList<>();

        for (ImBackup backup : backups) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", backup.getId());
            map.put("fileName", backup.getFileName());
            map.put("description", backup.getDescription());
            map.put("fileSize", backup.getFileSize());
            map.put("backupType", backup.getBackupType());
            map.put("status", backup.getStatus());
            map.put("createTime", backup.getCreateTime());
            map.put("completeTime", backup.getCompleteTime());
            map.put("creatorName", backup.getCreatorName());
            result.add(map);
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createBackup(String description) {
        logger.info("开始创建数据备份，描述: {}", description);

        String timestamp = LocalDateTime.now().format(SystemConstants.DATETIME_FORMAT_COMPACT);
        String fileName = "im_backup_" + timestamp + ".sql";

        // 创建备份记录
        ImBackup backup = new ImBackup();
        backup.setFileName(fileName);
        backup.setDescription(description != null && !description.isEmpty() ? description : "手动备份");
        backup.setBackupType("full");
        backup.setStatus(SystemConstants.STATUS_IN_PROGRESS);
        backup.setCreateTime(LocalDateTime.now());
        backup.setCreatorId(1L);
        backup.setCreatorName("系统管理员");

        imBackupMapper.insert(backup);

        // 异步执行备份
        performBackup(backup);

        Map<String, Object> result = new HashMap<>();
        result.put("id", backup.getId());
        result.put("fileName", fileName);
        result.put("description", backup.getDescription());
        result.put("status", backup.getStatus());
        result.put("createTime", backup.getCreateTime());

        logger.info("备份任务已创建，ID: {}, 文件名: {}", backup.getId(), fileName);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreBackup(Long backupId) {
        logger.info("开始恢复备份，ID: {}", backupId);

        ImBackup backup = imBackupMapper.selectById(backupId);
        if (backup == null) {
            throw new RuntimeException("备份文件不存在");
        }

        if (!SystemConstants.STATUS_COMPLETED.equals(backup.getStatus())) {
            throw new RuntimeException("备份文件状态异常，无法恢复");
        }

        if (backup.getFilePath() == null || backup.getFilePath().isEmpty()) {
            throw new RuntimeException("备份文件路径为空");
        }

        // 执行恢复
        performRestore(backup);

        logger.info("备份恢复完成，ID: {}", backupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBackup(Long backupId) {
        logger.info("删除备份，ID: {}", backupId);

        ImBackup backup = imBackupMapper.selectById(backupId);
        if (backup == null) {
            throw new RuntimeException("备份文件不存在");
        }

        if (backup.getFilePath() != null && !backup.getFilePath().isEmpty()) {
            try {
                Path filePath = Paths.get(backup.getFilePath());
                if (Files.deleteIfExists(filePath)) {
                    logger.info("已删除备份文件: {}", backup.getFilePath());
                }
            } catch (IOException e) {
                logger.warn("删除备份文件失败: {}, 将继续删除数据库记录", backup.getFilePath(), e);
            }
        }

        imBackupMapper.deleteById(backupId);

        logger.info("备份删除完成，ID: {}", backupId);
    }

    @Override
    public Map<String, Object> getBackupDetail(Long backupId) {
        ImBackup backup = imBackupMapper.selectById(backupId);
        if (backup == null) {
            throw new RuntimeException("备份文件不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", backup.getId());
        result.put("fileName", backup.getFileName());
        result.put("description", backup.getDescription());
        result.put("filePath", backup.getFilePath());
        result.put("fileSize", backup.getFileSize());
        result.put("backupType", backup.getBackupType());
        result.put("status", backup.getStatus());
        result.put("creatorId", backup.getCreatorId());
        result.put("creatorName", backup.getCreatorName());
        result.put("errorMessage", backup.getErrorMessage());
        result.put("createTime", backup.getCreateTime());
        result.put("completeTime", backup.getCompleteTime());

        return result;
    }

    @Override
    public Map<String, Object> exportUserData(Long userId) {
        logger.info("导出用户数据，userId: {}", userId);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "user_data_" + userId + "_" + timestamp + ".json";

        try {
            // 查询用户数据
            SysUser user = imUserMapper.selectImUserById(userId);
            if (user == null) {
                throw new RuntimeException("用户不存在");
            }

            // 构建导出数据
            Map<String, Object> userData = new HashMap<>();
            userData.put("user", user);
            userData.put("exportTime", LocalDateTime.now().toString());

            // 查询用户的消息
            ImMessage messageQuery = new ImMessage();
            messageQuery.setSenderId(userId);
            List<ImMessage> messages = imMessageMapper.selectImMessageList(messageQuery);
            userData.put("messageCount", messages.size());

            // 查询用户的会话
            List<ImConversationMember> members = imConversationMemberMapper.selectByUserId(userId);
            userData.put("conversationCount", members.size());

            // 保存到文件
            String filePath = backupPath + "/exports/" + fileName;
            Path exportPath = Paths.get(filePath);
            Files.createDirectories(exportPath.getParent());

            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(userData);
            Files.write(exportPath, json.getBytes());

            Map<String, Object> result = new HashMap<>();
            result.put("userId", userId);
            result.put("userName", user.getNickName());
            result.put("fileName", fileName);
            result.put("filePath", filePath);
            result.put("exportTime", LocalDateTime.now());
            result.put("fileSize", Files.size(exportPath));

            logger.info("用户数据导出完成，userId: {}, fileName: {}", userId, fileName);
            return result;

        } catch (Exception e) {
            logger.error("导出用户数据失败，userId: {}", userId, e);
            throw new BusinessException("导出用户数据失败");
        }
    }

    @Override
    public Map<String, Object> getBackupStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 使用 SQL 聚合替代加载全表
        java.util.Map<String, Object> countResult = imBackupMapper.countAndSumSize();
        stats.put("totalBackups", countResult.get("total_count"));
        stats.put("totalSize", countResult.get("total_size"));

        stats.put("completedCount", imBackupMapper.countByStatus(SystemConstants.STATUS_COMPLETED));

        ImBackup latestBackup = imBackupMapper.selectLatestByStatus(SystemConstants.STATUS_COMPLETED);
        if (latestBackup != null) {
            stats.put("lastBackupTime", latestBackup.getCreateTime());
            stats.put("lastBackupId", latestBackup.getId());
            stats.put("lastBackupFile", latestBackup.getFileName());
        }

        return stats;
    }

    /**
     * 执行数据库备份
     */
    private void performBackup(ImBackup backup) {
        backupExecutor.execute(() -> {
            Process process = null;
            try {
                logger.info("开始执行备份任务，ID: {}", backup.getId());

                // 确保备份目录存在
                Path backupDir = Paths.get(backupPath);
                Files.createDirectories(backupDir);

                String filePath = backupDir.resolve(backup.getFileName()).toString();

                // 构建mysqldump命令
                List<String> command = buildMysqldumpCommand();

                ProcessBuilder processBuilder = new ProcessBuilder(command);
                processBuilder.redirectErrorStream(true);

                process = processBuilder.start();

                // 写入备份文件
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(filePath)))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        writer.write(line);
                        writer.newLine();
                    }
                }

                boolean finished = process.waitFor(30, TimeUnit.MINUTES);
                if (!finished) {
                    process.destroyForcibly();
                    imBackupMapper.updateStatus(backup.getId(), SystemConstants.STATUS_FAILED, "备份超时(30分钟)");
                    logger.error("备份执行超时，ID: {}", backup.getId());
                    return;
                }

                int exitCode = process.exitValue();
                if (exitCode == 0) {
                    File backupFile = new File(filePath);
                    imBackupMapper.updateCompleteInfo(backup.getId(), filePath, backupFile.length());
                    logger.info("备份执行成功，ID: {}, 文件大小: {} bytes", backup.getId(), backupFile.length());
                } else {
                    imBackupMapper.updateStatus(backup.getId(), SystemConstants.STATUS_FAILED, "mysqldump退出码: " + exitCode);
                    logger.error("备份执行失败，退出码: {}", exitCode);
                }

            } catch (Exception e) {
                logger.error("备份执行异常，ID: {}", backup.getId(), e);
                imBackupMapper.updateStatus(backup.getId(), SystemConstants.STATUS_FAILED, "备份执行异常");
            } finally {
                if (process != null) {
                    process.destroy();
                }
            }
        });
    }

    /**
     * 执行数据库恢复
     */
    private void performRestore(ImBackup backup) {
        Process process = null;
        try {
            String filePath = backup.getFilePath();
            File backupFile = new File(filePath);

            if (!backupFile.exists()) {
                throw new BusinessException("备份文件不存在: " + filePath);
            }

            // 构建mysql命令
            List<String> command = buildMysqlCommand();
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);

            process = processBuilder.start();

            // 写入SQL文件
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
                 BufferedReader reader = new BufferedReader(new java.io.FileReader(backupFile))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    writer.write(line);
                    writer.newLine();
                }
            }

            boolean finished = process.waitFor(60, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException("恢复超时(60分钟)");
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                throw new BusinessException("恢复失败，mysql退出码: " + exitCode);
            }

            logger.info("数据库恢复成功，备份ID: {}", backup.getId());

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            logger.error("数据库恢复异常，备份ID: {}", backup.getId(), e);
            throw new BusinessException("数据库恢复失败");
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    /**
     * 构建mysqldump命令
     */
    private List<String> buildMysqldumpCommand() {
        List<String> command = new ArrayList<>();
        command.add("mysqldump");
        command.add("--single-transaction");
        command.add("--routines");
        command.add("--triggers");
        command.add("--events");

        // 从JDBC URL中提取数据库连接信息
        String dbName = extractDatabaseName(datasourceUrl);
        String host = extractHost(datasourceUrl);
        String port = extractPort(datasourceUrl);

        command.add("--host=" + host);
        command.add("--port=" + port);
        command.add("--user=" + datasourceUsername);

        if (datasourcePassword != null && !datasourcePassword.isEmpty()) {
            command.add("--password=" + datasourcePassword);
        }

        command.add(dbName);

        return command;
    }

    /**
     * 构建mysql命令
     */
    private List<String> buildMysqlCommand() {
        List<String> command = new ArrayList<>();
        command.add("mysql");

        String host = extractHost(datasourceUrl);
        String port = extractPort(datasourceUrl);
        String dbName = extractDatabaseName(datasourceUrl);

        command.add("--host=" + host);
        command.add("--port=" + port);
        command.add("--user=" + datasourceUsername);

        if (datasourcePassword != null && !datasourcePassword.isEmpty()) {
            command.add("--password=" + datasourcePassword);
        }

        command.add(dbName);

        return command;
    }

    /**
     * 从JDBC URL中提取数据库名
     */
    private String extractDatabaseName(String url) {
        // 格式: jdbc:mysql://host:port/database
        String[] parts = url.split("/");
        if (parts.length > 0) {
            String lastPart = parts[parts.length - 1];
            // 移除参数
            int paramIndex = lastPart.indexOf("?");
            if (paramIndex > 0) {
                lastPart = lastPart.substring(0, paramIndex);
            }
            return lastPart;
        }
        return "ruoyi-im";
    }

    /**
     * 从JDBC URL中提取主机
     */
    private String extractHost(String url) {
        // 格式: jdbc:mysql://host:port/database
        String[] parts = url.split("//");
        if (parts.length > 1) {
            String hostPort = parts[1].split("/")[0];
            String[] hostParts = hostPort.split(":");
            return hostParts[0];
        }
        return "localhost";
    }

    /**
     * 从JDBC URL中提取端口
     */
    private String extractPort(String url) {
        // 格式: jdbc:mysql://host:port/database
        String[] parts = url.split("//");
        if (parts.length > 1) {
            String hostPort = parts[1].split("/")[0];
            String[] hostParts = hostPort.split(":");
            if (hostParts.length > 1) {
                return hostParts[1];
            }
        }
        return "3306";
    }
}
