package com.itxinfei.im.im.util;

import com.itxinfei.im.im.config.ImConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 消息内容加解密（AES-256-GCM）
 *
 * <p>密文格式为 Base64(iv || ciphertext)，本身不携带密钥版本，因此解密时按以下顺序尝试：
 * 调用方指定的版本 → 当前版本 → 密钥环中的其余版本。这样轮换密钥后，旧消息仍可读。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Component
public class MessageEncryptionUtil {

    private static final Logger log = LoggerFactory.getLogger(MessageEncryptionUtil.class);

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

    private static final int MIN_CIPHERTEXT_LENGTH = 16;
    private static final int MIN_ENCRYPTED_CONTENT_LENGTH = 20;

    @Autowired
    private ImConfig imConfig;

    private boolean encryptionEnabled;
    private String encryptionKey;
    private Integer keyVersion = 1;

    /** 按版本号索引的可用密钥，含当前密钥与 keyring 中的历史密钥 */
    private final Map<Integer, SecretKey> keyRing = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        if (imConfig != null && imConfig.getMessage() != null && imConfig.getMessage().getEncryption() != null) {
            ImConfig.Encryption cfg = imConfig.getMessage().getEncryption();
            this.encryptionEnabled = cfg.getEnabled();
            this.encryptionKey = cfg.getKey();
            Integer configuredVersion = cfg.getKeyVersion();
            if (configuredVersion != null && configuredVersion > 0) {
                this.keyVersion = configuredVersion;
            }

            keyRing.clear();
            loadKeyring(cfg.getKeyring());
            // 当前密钥覆盖同版本的历史密钥
            if (encryptionKey != null && !encryptionKey.isEmpty()) {
                SecretKey current = deriveKey(encryptionKey);
                if (current != null) {
                    keyRing.put(keyVersion, current);
                }
            }
            log.info("消息加密配置已加载 - 启用: {}, 当前版本: {}, 可用密钥版本: {}",
                    encryptionEnabled, keyVersion, keyRing.keySet());
        } else {
            log.warn("消息加密配置未正确加载，使用默认值");
            this.encryptionEnabled = false;
            this.encryptionKey = null;
        }
    }

    /**
     * 解析历史密钥环，格式 "版本:密钥;版本:密钥"
     *
     * @param keyring 配置值，可为空
     */
    private void loadKeyring(String keyring) {
        if (keyring == null || keyring.isBlank()) {
            return;
        }
        for (String entry : keyring.split(";")) {
            int idx = entry.indexOf(':');
            if (idx <= 0) {
                log.warn("加密 keyring 条目缺少版本前缀，已忽略: {}", entry);
                continue;
            }
            try {
                int version = Integer.parseInt(entry.substring(0, idx).trim());
                String key = entry.substring(idx + 1).trim();
                if (key.isEmpty()) {
                    continue;
                }
                SecretKey spec = deriveKey(key);
                if (spec != null) {
                    keyRing.put(version, spec);
                }
            } catch (NumberFormatException e) {
                log.warn("加密 keyring 条目版本号非法，已忽略: {}", entry);
            }
        }
    }

    public String encryptMessage(String plaintext) {
        if (!encryptionEnabled || plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }
        try {
            SecretKey key = getSecretKey(keyVersion);
            if (key == null) {
                log.warn("当前密钥版本 {} 未配置密钥，消息以明文存储", keyVersion);
                return plaintext;
            }
            byte[] iv = generateIv();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception e) {
            log.error("Message encryption failed", e);
            return plaintext;
        }
    }

    /**
     * 解密：按“当前版本 → 密钥环其余版本”顺序自动尝试，适用于轮换后的旧消息
     *
     * @param encrypted 密文
     * @return 明文；无法解密返回占位符
     */
    public String decryptMessage(String encrypted) {
        return decryptMessageWithVersion(encrypted, null);
    }

    /**
     * 解密（可按消息落库的密钥版本优先尝试）
     *
     * @param encrypted 密文
     * @param version   消息记录的密钥版本，可为空
     * @return 明文；无法解密返回占位符
     */
    public String decryptMessageWithVersion(String encrypted, Integer version) {
        if (!encryptionEnabled || encrypted == null || encrypted.isEmpty()) {
            return encrypted;
        }
        // 非 Base64 加密格式（历史明文或短文本），原样返回
        if (!isEncryptedFormat(encrypted)) {
            return encrypted;
        }

        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(encrypted);
        } catch (IllegalArgumentException e) {
            log.debug("Content is not valid Base64, treating as plaintext");
            return encrypted;
        }
        if (decoded.length < GCM_IV_LENGTH + MIN_CIPHERTEXT_LENGTH) {
            return encrypted;
        }

        ByteBuffer buffer = ByteBuffer.wrap(decoded);
        byte[] iv = new byte[GCM_IV_LENGTH];
        buffer.get(iv);
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);

        for (Integer candidate : candidateVersions(version)) {
            SecretKey key = getSecretKey(candidate);
            if (key == null) {
                continue;
            }
            try {
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
                String plain = new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
                log.debug("消息解密成功: 密钥版本={}", candidate);
                return plain;
            } catch (java.security.GeneralSecurityException e) {
                // 密钥不匹配或数据被篡改，换下一个版本继续试
            } catch (Exception e) {
                log.error("Message decryption failed on version {}", candidate, e);
            }
        }
        log.warn("消息解密失败：所有密钥版本均无法匹配, 已尝试版本={}", candidateVersions(version));
        return "[无法解析的消息]";
    }

    /**
     * 候选密钥版本：显式版本 → 当前版本 → 密钥环其余版本
     */
    private List<Integer> candidateVersions(Integer explicit) {
        LinkedHashSet<Integer> versions = new LinkedHashSet<>();
        if (explicit != null && explicit > 0) {
            versions.add(explicit);
        }
        versions.add(keyVersion);
        versions.addAll(keyRing.keySet());
        return new ArrayList<>(versions);
    }

    /**
     * 检查字符串是否为加密格式（Base64 且长度足够）
     */
    private boolean isEncryptedFormat(String content) {
        if (content == null || content.length() < MIN_ENCRYPTED_CONTENT_LENGTH) {
            return false;
        }
        try {
            Base64.getDecoder().decode(content);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 取指定版本的密钥，未配置返回 null
     */
    private SecretKey getSecretKey(Integer version) {
        if (version == null) {
            return null;
        }
        return keyRing.get(version);
    }

    /**
     * 从任意字符串派生出 AES-256 密钥（SHA-256 摘要）
     */
    private SecretKey deriveKey(String rawKey) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, ALGORITHM);
        } catch (Exception e) {
            log.error("Failed to generate secret key", e);
            return null;
        }
    }

    private byte[] generateIv() {
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    public boolean isEncryptionEnabled() {
        return encryptionEnabled;
    }

    /** 当前加密密钥版本，写入消息时落库到 encryption_key_version */
    public Integer getKeyVersion() {
        return keyVersion;
    }

    public void setEncryptionEnabled(boolean encryptionEnabled) {
        this.encryptionEnabled = encryptionEnabled;
    }

    public void setEncryptionKey(String encryptionKey) {
        this.encryptionKey = encryptionKey;
        SecretKey derived = (encryptionKey == null || encryptionKey.isEmpty()) ? null : deriveKey(encryptionKey);
        if (derived != null) {
            keyRing.put(keyVersion, derived);
        } else {
            keyRing.remove(keyVersion);
        }
    }
}
