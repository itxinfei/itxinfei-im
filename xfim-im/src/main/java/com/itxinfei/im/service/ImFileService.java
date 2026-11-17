package com.itxinfei.im.service;

import com.itxinfei.common.core.domain.entity.SysUser;

import com.itxinfei.im.dto.file.ImFileUploadRequest;
import com.itxinfei.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.im.vo.file.ImFileVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件服务接口
 *
 * @author itxinfei
 */
public interface ImFileService {

    /**
     * 上传文件
     *
     * @param file 文件
     * @param userId 用户ID
     * @return 文件信息
     */
    ImFileVO uploadFile(MultipartFile file, Long userId);

    /**
     * 批量上传文件
     *
     * @param files 文件列表
     * @param userId 用户ID
     * @return 文件信息列表
     */
    List<ImFileVO> uploadFiles(List<MultipartFile> files, Long userId);

    /**
     * 下载文件
     *
     * @param fileId 文件ID
     * @param userId 用户ID
     */
    void downloadFile(Long fileId, Long userId);

    /**
     * 删除文件
     *
     * @param fileId 文件ID
     * @param userId 用户ID
     */
    void deleteFile(Long fileId, Long userId);

    /**
     * 批量删除文件
     *
     * @param fileIds 文件ID列表
     * @param userId 用户ID
     */
    void batchDeleteFiles(List<Long> fileIds, Long userId);

    /**
     * 获取文件列表
     *
     * @param userId 用户ID
     * @param fileType 文件类型
     * @return 文件列表
     */
    List<ImFileVO> getFileList(Long userId, String fileType);

    /**
     * 获取文件详情
     *
     * @param fileId 文件ID
     * @return 文件详情
     */
    ImFileVO getFileById(Long fileId);

    /**
     * 获取存储统计
     *
     * @return 存储统计信息
     */
    ImFileStatisticsVO getStorageStatistics();
}
