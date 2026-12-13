package net.micode.notes.ai;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 大模型接入配置持久化存储类（基于 {@link SharedPreferences}）。
 */
public final class LlmConfigStore {
    private static final String PREF_FILE = "minotes_llm_config";
    private static final String KEY_BASE_URL = "llm_base_url";
    private static final String KEY_API_KEY = "llm_api_key";
    private static final String KEY_MODEL = "llm_model";

    private LlmConfigStore() {
    }

    /**
     * 从本地存储加载大模型配置。
     *
     * @param context Android 上下文
     * @return 当前保存的 {@link LlmConfig}
     */
    public static LlmConfig load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        String baseUrl = prefs.getString(KEY_BASE_URL, LlmConfig.DEFAULT_BASE_URL);
        String apiKey = prefs.getString(KEY_API_KEY, "");
        String model = prefs.getString(KEY_MODEL, LlmConfig.DEFAULT_MODEL);
        return new LlmConfig(baseUrl, apiKey, model, LlmConfig.DEFAULT_TIMEOUT_MS);
    }

    /**
     * 将大模型配置持久化保存至本地。
     *
     * @param context Android 上下文
     * @param config  待保存的配置对象
     */
    public static void save(Context context, LlmConfig config) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_BASE_URL, config.getBaseUrl())
                .putString(KEY_API_KEY, config.getApiKey())
                .putString(KEY_MODEL, config.getModel())
                .apply();
    }
}
