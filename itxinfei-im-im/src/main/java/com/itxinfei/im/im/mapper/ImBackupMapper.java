package com.itxinfei.im.im.mapper;

import com.itxinfei.im.common.core.domain.entity.SysUser;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.im.im.domain.ImBackup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据备份Mapper接口
 *
 * @author itxinfei（心飞为你飞）
 */
@Mapper
public interface ImBackupMapper extends BaseMapper<ImBackup> {

    /**
     * 查询所有备份记录（按创建时间倒序）
     *
     * @return 备份记录列表
     */
    List<ImBackup> selectAllOrderByCreateTime();

    /**
     * 根据状态查询备份记录
     *
     * @param status 状态
     * @return 备份记录列表
     */
    List<ImBackup> selectByStatus(@Param("status") String status);

    /**
     * 根据备份类型查询备份记录
     *
     * @param backupType 备份类型
     * @return 备份记录列表
     */
    List<ImBackup> selectByBackupType(@Param("backupType") String backupType);

    /**
     * 更新备份状态
     *
     * @param id 备份ID
     * @param status 状态
     * @param errorMessage 错误信息
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("errorMessage") String errorMessage);

    /**
     * 更新备份完成信息
     *
     * @param id 备份ID
     * @param filePath 文件路径
     * @param fileSize 文件大小
     * @return 影响行数
     */
    int updateCompleteInfo(@Param("id") Long id,
                           @Param("filePath") String filePath,
                           @Param("fileSize") Long fileSize);

    /**
     * 统计备份总数和总大小
     *
     * @return 包含 total_count 和 total_size 的 Map
     */
    @org.apache.ibatis.annotations.Select("SELECT COUNT(*) AS total_count, COALESCE(SUM(file_size), 0) AS total_size FROM im_backup")
    java.util.Map<String, Object> countAndSumSize();

    /**
     * 统计已完成备份数量
     *
     * @return 已完成备份数量
     */
    @org.apache.ibatis.annotations.Select("SELECT COUNT(*) FROM im_backup WHERE status = #{status}")
    int countByStatus(@Param("status") String status);

    /**
     * 获取最新完成的备份
     *
     * @return 最新备份记录
     */
    @org.apache.ibatis.annotations.Select("SELECT * FROM im_backup WHERE status = #{status} ORDER BY create_time DESC LIMIT 1")
    ImBackup selectLatestByStatus(@Param("status") String status);
}
