package com.base.encrty;

import cn.hutool.crypto.symmetric.AES;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES 对称加密算法，加密和解密都是用同一个密钥
 */
public class AESDemo {
    // 固定密钥（实际项目放配置中心）
    private static final String AES_KEY = "12345678901234567890123456789012"; // 32位

    public static void main(String[] args) throws Exception {
        String phone = "13812345678";

        // 第一次加密
        String encrypt1 = encrypt(phone);
        // 第二次加密
        String encrypt2 = encrypt(phone);

        System.out.println("原始手机号: " + phone);
        System.out.println("第一次加密: " + encrypt1);
        System.out.println("第二次加密: " + encrypt2);
        System.out.println("两次结果是否相同: " + encrypt1.equals(encrypt2));

        // 解密验证
        System.out.println("解密1结果: " + decrypt(encrypt1));
        System.out.println("解密2结果: " + decrypt(encrypt2));
    }

    // AES 加密（每次随机生成 IV）
    public static String encrypt(String content) throws Exception {
        SecretKey key = generateKey();
        // 关键：每次都随机生成 IV
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
        byte[] encrypted = cipher.doFinal(content.getBytes());

        // 把 IV 拼在密文前面，解密时需要
        byte[] result = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);

        return Base64.getEncoder().encodeToString(result);
    }

    // AES 解密
    public static String decrypt(String encryptStr) throws Exception {
        byte[] data = Base64.getDecoder().decode(encryptStr);
        // 前16位是 IV
        byte[] iv = new byte[16];
        System.arraycopy(data, 0, iv, 0, iv.length);
        byte[] encrypted = new byte[data.length - iv.length];
        System.arraycopy(data, iv.length, encrypted, 0, encrypted.length);

        SecretKey key = generateKey();
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);
        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted);
    }

    private static SecretKey generateKey() {
        return new javax.crypto.spec.SecretKeySpec(AES_KEY.getBytes(), "AES");
    }
}
