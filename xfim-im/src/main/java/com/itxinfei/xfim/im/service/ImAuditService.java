package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.domain.ImAuditLog;
import com.itxinfei.xfim.im.vo.audit.AuditLogListVO;
import com.itxinfei.xfim.im.vo.audit.AuditStatisticsVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审计日志服务接口
 *
 * @author itxinfei
 */
public interface ImAuditService {

    /**
     * 获取审计日志列表（分页）
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param userId 用户ID（可选）
     * @param operationType 操作类型（可选）
     * @param operationResult 操作结果（可选）
     * @param startTime 开始时间（可选）
     * @param endTime 结束时间（可选）
     * @return 分页结果
     */
    AuditLogListVO getAuditLogList(Integer pageNum, Integer pageSize, Long userId,
                                   String operationType, String operationResult,
                                   LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据ID获取审计日志详情
     *
     * @param id 日志ID
     * @return 日志详情
     */
    ImAuditLog getAuditLogById(Long id);

    /**
     * 获取用户操作日志
     *
     * @param userId 用户ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 日志列表
     */
    List<ImAuditLog> getUserLogs(Long userId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取审计统计信息
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 统计信息
     */
    AuditStatisticsVO getStatistics(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 删除过期日志
     *
     * @param beforeDate 删除此日期之前的日志
     * @return 删除数量
     */
    int deleteExpiredLogs(LocalDateTime beforeDate);

    /**
     * 记录审计日志
     *
     * @param auditLog 审计日志
     */
    void saveAuditLog(ImAuditLog auditLog);
}
