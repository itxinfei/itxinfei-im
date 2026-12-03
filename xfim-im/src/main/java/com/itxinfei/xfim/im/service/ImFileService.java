package com.itxinfei.xfim.im.service;

import com.itxinfei.xfim.common.core.domain.entity.SysUser;

import com.itxinfei.xfim.im.dto.file.ImFileUploadRequest;
import com.itxinfei.xfim.im.vo.file.ImFileStatisticsVO;
import com.itxinfei.xfim.im.vo.file.ImFileVO;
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

    /**
     * 初始化客户端直传：命中 md5 秒传直接返回可读地址，否则返回预签名 PUT 地址
     *
     * @param fileName    原始文件名（用于扩展名白名单校验与展示）
     * @param fileSize    文件字节数
     * @param contentType MIME，可为空
     * @param md5         文件 md5（客户端计算，用于秒传；可为空则跳过秒传）
     * @param userId      上传者
     */
    com.itxinfei.xfim.im.vo.file.ImFileDirectUploadVO initDirectUpload(String fileName, Long fileSize,
                                                                 String contentType, String md5, Long userId);

    /**
     * 客户端直传完成确认：校验对象已落存储，置为 ACTIVE 并异步生成缩略图
     *
     * @param fileId 文件ID
     * @param userId 上传者
     */
    ImFileVO confirmDirectUpload(Long fileId, Long userId);
}
