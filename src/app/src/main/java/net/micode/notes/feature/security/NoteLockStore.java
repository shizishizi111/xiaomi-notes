package net.micode.notes.feature.security;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * 隐私便签锁定列表与加盐 PIN 哈希本地存储类。
 */
public final class NoteLockStore {
    private static final String PREF_NAME = "minotes_privacy_lock";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_LOCKED_IDS = "locked_note_ids";

    private NoteLockStore() {
    }

    /**
     * 判断当前是否已配置隐私锁 PIN 码。
     *
     * @param context Android 上下文
     * @return 已配置返回 {@code true}
     */
    public static boolean hasPinConfigured(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return !prefs.getString(KEY_PIN_SALT, "").isEmpty()
                && !prefs.getString(KEY_PIN_HASH, "").isEmpty();
    }

    /**
     * 设置或更新全局隐私锁 PIN 码（仅保存随机盐与 SHA-256 哈希）。
     *
     * @param context Android 上下文
     * @param pin     4~6 位数字 PIN
     */
    public static void setPin(Context context, String pin) {
        String salt = PinHashHelper.generateSalt();
        String hash = PinHashHelper.hashPin(pin, salt);
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_PIN_SALT, salt)
                .putString(KEY_PIN_HASH, hash)
                .apply();
    }

    /**
     * 验证用户输入的 PIN 码是否正确。
     *
     * @param context  Android 上下文
     * @param inputPin 输入 PIN 字符串
     * @return 校验通过返回 {@code true}
     */
    public static boolean verifyPin(Context context, String inputPin) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String salt = prefs.getString(KEY_PIN_SALT, "");
        String hash = prefs.getString(KEY_PIN_HASH, "");
        return PinHashHelper.verifyPin(inputPin, salt, hash);
    }

    /**
     * 判断指定便签 ID 是否已启用隐私锁定。
     *
     * @param context Android 上下文
     * @param noteId  便签 ID
     * @return 已锁定返回 {@code true}
     */
    public static boolean isNoteLocked(Context context, long noteId) {
        if (noteId <= 0) {
            return false;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        Set<String> locked = prefs.getStringSet(KEY_LOCKED_IDS, null);
        return locked != null && locked.contains(String.valueOf(noteId));
    }

    /**
     * 将指定便签加入隐私锁定集合。
     *
     * @param context Android 上下文
     * @param noteId  便签 ID
     */
    public static void lockNote(Context context, long noteId) {
        if (noteId <= 0) {
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        Set<String> updated = new HashSet<String>(
                prefs.getStringSet(KEY_LOCKED_IDS, new HashSet<String>()));
        updated.add(String.valueOf(noteId));
        prefs.edit().putStringSet(KEY_LOCKED_IDS, updated).apply();
    }

    /**
     * 解除指定便签的隐私锁定状态。
     *
     * @param context Android 上下文
     * @param noteId  便签 ID
     */
    public static void unlockNote(Context context, long noteId) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        Set<String> current = prefs.getStringSet(KEY_LOCKED_IDS, null);
        if (current == null) {
            return;
        }
        Set<String> updated = new HashSet<String>(current);
        updated.remove(String.valueOf(noteId));
        prefs.edit().putStringSet(KEY_LOCKED_IDS, updated).apply();
    }
}
