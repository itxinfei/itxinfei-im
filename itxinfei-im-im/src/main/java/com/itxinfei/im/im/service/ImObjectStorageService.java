package com.itxinfei.im.im.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 对象存储抽象
 *
 * <p>屏蔽本地磁盘与 MinIO 的差异，业务层只认 objectKey（相对路径，如 2026/11/25/uuid.png）。
 * 由 file.storage.type 决定具体实现：local（默认）/ minio。</p>
 *
 * @author itxinfei（心飞为你飞）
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
     * 生成客户端直传（PUT）用的预签名地址。
     *
     * <p>客户端拿到后直接把文件 PUT 到对象存储，字节不经过应用服务器。
     * local 等不支持直传的实现返回 null，调用方需降级为后端中转上传。</p>
     *
     * @param objectKey   相对路径
     * @param contentType MIME，可为空
     */
    String presignedPutUrl(String objectKey, String contentType);

    /**
     * 本地实现下的绝对路径；MinIO 实现返回 null
     */
    String getLocalAbsolutePath(String objectKey);

    /**
     * 对象字节数
     *
     * @param objectKey 相对路径
     * @return 字节数；对象不存在或不可读返回 -1
     */
    long statSize(String objectKey);

    /**
     * 服务端合并多个已存在对象为一个新对象（S3 UploadPartCopy，不走应用带宽）
     *
     * <p>除最后一段外每段需 ≥5MiB，否则存储端会拒绝；调用方失败时应降级为 concatObjects。</p>
     *
     * @param targetKey    合并后的对象键
     * @param sourceKeys   源对象键，按顺序拼接
     * @param contentType  MIME，可为空
     * @return 合并成功返回 true；存储端不支持或失败返回 false
     */
    boolean composeObjects(String targetKey, java.util.List<String> sourceKeys, String contentType);

    /**
     * 流式拼接多个已存在对象为一个新对象（记忆驻留恒定，失败抛异常）
     *
     * @param targetKey   合并后的对象键
     * @param sourceKeys  源对象键，按顺序拼接
     * @param contentType MIME，可为空
     */
    void concatObjects(String targetKey, java.util.List<String> sourceKeys, String contentType);


    /**
     * 是否本地存储
     */
    boolean isLocal();
}
