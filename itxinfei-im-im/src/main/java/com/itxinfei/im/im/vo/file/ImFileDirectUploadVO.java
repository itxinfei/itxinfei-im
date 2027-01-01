package com.itxinfei.im.im.vo.file;

import lombok.Data;

import java.io.Serializable;

/**
 * 客户端直传初始化结果
 *
 * <p>fast=true 表示服务端已命中秒传（同 md5 的文件已存在），客户端无需再传，
 * 直接用 fileId / fileUrl 即可；fast=false 时把字节 PUT 到 uploadUrl（method=PUT），
 * 成功后调 /direct-upload/confirm/{fileId} 确认。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Data
public class ImFileDirectUploadVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件资产ID（confirm 时用） */
    private Long fileId;

    /** 原始文件名 */
    private String fileName;

    /** 桶内对象键，形如 2026/11/25/uuid.png */
    private String objectKey;

    /** 预签名上传地址（fast=true 时为 null） */
    private String uploadUrl;

    /** 上传地址的 HTTP 方法，固定 PUT */
    private String method = "PUT";

    /** 链接有效期（秒） */
    private Integer expiresInSeconds;

    /** 是否秒传命中 */
    private Boolean fast = Boolean.FALSE;

    /** 秒传命中时可直接使用的读取地址（预签名 GET） */
    private String fileUrl;
}
