package com.itxinfei.im.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 对象存储抽象
 *
 * <p>屏蔽本地磁盘与 MinIO 的差异，业务层只认 objectKey（相对路径，如 2026/11/25/uuid.png）。
 * 由 file.storage.type 决定具体实现：local（默认）/ minio。</p>
 *
 * @author itxinfei
 */
public interface ImObjectStorageService {

    /**
     * 当前存储类型标识（local / minio），用于诊断与健康检查
     */
    String type();

    /**
     * 写入对象
     *
     * @param objectKey   相对路径
     * @param file        上传文件
     * @param contentType MIME，可为空
     */
    void put(String objectKey, MultipartFile file, String contentType);

    /**
     * 写入对象（流式，用于分片合并、缩略图等场景）
     *
     * @param objectKey 相对路径
     * @param in        输入流（调用方负责关闭）
     * @param size      字节数，未知传 -1
     * @param contentType MIME，可为空
     */
    void put(String objectKey, InputStream in, long size, String contentType);

    /**
     * 读取对象
     */
    InputStream get(String objectKey);

    /**
     * 删除对象（不存在时静默返回）
     */
    void delete(String objectKey);

    /**
     * 对象是否存在
     */
    boolean exists(String objectKey);

    /**
     * 获取可访问 URL。
     * local 返回 url-prefix + objectKey；minio 返回预签名 URL。
     */
    String getUrl(String objectKey);

    /**
     * 本地实现下的绝对路径；MinIO 实现返回 null
     */
    String getLocalAbsolutePath(String objectKey);

    /**
     * 是否本地存储
     */
    boolean isLocal();
}
