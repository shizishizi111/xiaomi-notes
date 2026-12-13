package net.micode.notes.feature.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 隐私便签 PIN 码加盐哈希校验工具类。
 * <p>
 * 仅保存随机盐与 SHA-256 摘要，绝不明文持久化用户的 PIN 码，
 * 并使用常量时间比对防止侧信道计时差异。
 */
public final class PinHashHelper {
    private static final int MIN_PIN_LEN = 4;
    private static final int MAX_PIN_LEN = 6;
    private static final int SALT_BYTES = 16;

    private PinHashHelper() {
    }

    /**
     * 校验 PIN 码格式是否合法（必须为 4 到 6 位纯数字）。
     *
     * @param pin 待校验 PIN 字符串
     * @return 合法返回 {@code true}
     */
    public static boolean isValidPin(String pin) {
        if (pin == null || pin.length() < MIN_PIN_LEN || pin.length() > MAX_PIN_LEN) {
            return false;
        }
        for (int i = 0; i < pin.length(); i++) {
            char ch = pin.charAt(i);
            if (ch < '0' || ch > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * 生成密码学安全的随机十六进制盐值。
     *
     * @return 32 位十六进制盐字符串
     */
    public static String generateSalt() {
        byte[] bytes = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    /**
     * 使用指定盐值对合法 PIN 码计算 SHA-256 摘要。
     *
     * @param pin  4~6 位数字 PIN
     * @param salt 随机盐字符串
     * @return 十六进制哈希摘要
     */
    public static String hashPin(String pin, String salt) {
        if (!isValidPin(pin)) {
            throw new IllegalArgumentException("PIN 必须为 4 至 6 位数字");
        }
        if (salt == null || salt.isEmpty()) {
            throw new IllegalArgumentException("盐值不能为空");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] raw = (salt + ":" + pin).getBytes(StandardCharsets.UTF_8);
            return toHex(digest.digest(raw));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    /**
     * 校验用户输入 PIN 是否与已保存的盐值及哈希匹配。
     *
     * @param inputPin     待验证 PIN
     * @param salt         已存盐值
     * @param expectedHash 已存哈希摘要
     * @return 匹配返回 {@code true}
     */
    public static boolean verifyPin(String inputPin, String salt, String expectedHash) {
        if (!isValidPin(inputPin) || salt == null || expectedHash == null) {
            return false;
        }
        String actualHash = hashPin(inputPin, salt);
        return constantTimeEquals(actualHash, expectedHash);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            int val = b & 0xFF;
            if (val < 16) {
                sb.append('0');
            }
            sb.append(Integer.toHexString(val));
        }
        return sb.toString();
    }
}
