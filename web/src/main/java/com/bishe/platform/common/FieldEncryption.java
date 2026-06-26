package com.bishe.platform.common;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * AES-256-GCM 字段加密工具
 * 用于加密敏感字段（联系方式、身份信息等）
 */
public class FieldEncryption {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final SecretKey secretKey;

    public FieldEncryption(String configuredKey) {
        byte[] keyBytes = decodeKey(configuredKey);
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    public static boolean isValidKey(String configuredKey) {
        try {
            decodeKey(configuredKey);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public static boolean isValidAes256Key(String configuredKey) {
        try {
            return decodeKey(configuredKey).length == 32;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * 加密明文
     * @param plaintext 明文
     * @return Base64编码的密文（包含IV）
     */
    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            return "";
        }

        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);

            byte[] plaintextBytes = plaintext.getBytes(StandardCharsets.UTF_8);
            byte[] ciphertext = cipher.doFinal(plaintextBytes);

            // 组合 IV + 密文
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            byteBuffer.put(iv);
            byteBuffer.put(ciphertext);

            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            throw new IllegalStateException("加密失败", e);
        }
    }

    /**
     * 解密密文
     * @param ciphertext Base64编码的密文（包含IV）
     * @return 明文
     */
    public String decrypt(String ciphertext) {
        if (ciphertext == null || ciphertext.isBlank()) {
            return "";
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(ciphertext);

            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);
            byte[] ciphertextBytes = new byte[byteBuffer.remaining()];
            byteBuffer.get(ciphertextBytes);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            byte[] plaintextBytes = cipher.doFinal(ciphertextBytes);
            return new String(plaintextBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("解密失败", e);
        }
    }

    /**
     * 生成随机密钥（用于初始化配置）
     * @return Base64编码的密钥
     */
    public static String generateKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
            keyGenerator.init(256);
            SecretKey key = keyGenerator.generateKey();
            return Base64.getEncoder().encodeToString(key.getEncoded());
        } catch (Exception e) {
            throw new IllegalStateException("密钥生成失败", e);
        }
    }

    private static byte[] decodeKey(String configuredKey) {
        if (configuredKey == null || configuredKey.isBlank()) {
            throw new IllegalArgumentException("字段加密密钥不能为空");
        }
        String key = configuredKey.trim();
        byte[] base64Decoded = tryDecodeBase64(key);
        if (isValidAesKeyLength(base64Decoded)) {
            return base64Decoded;
        }
        byte[] hexDecoded = tryDecodeHex(key);
        if (isValidAesKeyLength(hexDecoded)) {
            return hexDecoded;
        }
        throw new IllegalArgumentException("字段加密密钥必须是16/24/32字节的Base64或Hex编码");
    }

    private static byte[] tryDecodeBase64(String key) {
        try {
            return Base64.getDecoder().decode(key);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static byte[] tryDecodeHex(String key) {
        if (key.length() % 2 != 0) {
            return null;
        }
        for (int index = 0; index < key.length(); index += 1) {
            if (Character.digit(key.charAt(index), 16) < 0) {
                return null;
            }
        }
        try {
            return HexFormat.of().parseHex(key);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static boolean isValidAesKeyLength(byte[] keyBytes) {
        if (keyBytes == null) {
            return false;
        }
        return keyBytes.length == 16 || keyBytes.length == 24 || keyBytes.length == 32;
    }
}
