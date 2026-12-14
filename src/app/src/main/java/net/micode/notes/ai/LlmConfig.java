package net.micode.notes.ai;

/**
 * 大语言模型（LLM）接入配置不可变值对象。
 * <p>
 * 兼容 OpenAI {@code /v1/chat/completions} 协议（如 DeepSeek、通义千问、OpenAI 等）。
 * 默认不内置任何 API Key，需由用户在应用设置页中运行时填写。
 */
public final class LlmConfig {
    /** 默认接口地址（OpenAI 兼容格式） */
    public static final String DEFAULT_BASE_URL = "https://api.deepseek.com/v1";
    /** 默认模型名称 */
    public static final String DEFAULT_MODEL = "deepseek-chat";
    /** 默认网络超时时间（毫秒） */
    public static final int DEFAULT_TIMEOUT_MS = 25000;

    private final String mBaseUrl;
    private final String mApiKey;
    private final String mModel;
    private final int mTimeoutMs;

    /**
     * 构造 LLM 配置对象，并对空白字段应用安全默认值与格式规范化。
     *
     * @param baseUrl   API 基础地址（如 {@code https://api.deepseek.com/v1}）
     * @param apiKey    用户提供的 API 密钥
     * @param model     模型标识名称
     * @param timeoutMs 请求超时时间（毫秒）
     */
    public LlmConfig(String baseUrl, String apiKey, String model, int timeoutMs) {
        String normalizedUrl = baseUrl == null ? "" : baseUrl.trim();
        while (normalizedUrl.endsWith("/")) {
            normalizedUrl = normalizedUrl.substring(0, normalizedUrl.length() - 1);
        }
        this.mBaseUrl = normalizedUrl.isEmpty() ? DEFAULT_BASE_URL : normalizedUrl;
        this.mApiKey = apiKey == null ? "" : apiKey.trim();
        String trimmedModel = model == null ? "" : model.trim();
        this.mModel = trimmedModel.isEmpty() ? DEFAULT_MODEL : trimmedModel;
        this.mTimeoutMs = timeoutMs > 0 ? timeoutMs : DEFAULT_TIMEOUT_MS;
    }

    /**
     * 创建默认配置（不含 API Key）。
     *
     * @return 默认 {@link LlmConfig} 实例
     */
    public static LlmConfig createDefault() {
        return new LlmConfig(DEFAULT_BASE_URL, "", DEFAULT_MODEL, DEFAULT_TIMEOUT_MS);
    }

    /**
     * 获取规范化后的接口基础 URL（不含末尾斜杠）。
     *
     * @return Base URL
     */
    public String getBaseUrl() {
        return mBaseUrl;
    }

    /**
     * 获取用户配置的 API Key。
     *
     * @return API Key 字符串
     */
    public String getApiKey() {
        return mApiKey;
    }

    /**
     * 获取目标对话模型名称。
     *
     * @return 模型名称
     */
    public String getModel() {
        return mModel;
    }

    /**
     * 获取请求超时毫秒数。
     *
     * @return 超时时间（毫秒）
     */
    public int getTimeoutMs() {
        return mTimeoutMs;
    }

    /**
     * 拼接完整的 Chat Completions 请求端点地址。
     *
     * @return 完整请求 URL
     */
    public String getChatCompletionsUrl() {
        if (mBaseUrl.endsWith("/chat/completions")) {
            return mBaseUrl;
        }
        return mBaseUrl + "/chat/completions";
    }

    /**
     * 检查当前配置是否具备发起真实大模型请求所需的全部条件。
     *
     * @return 当 Base URL、API Key 与模型名均非空时返回 {@code true}
     */
    public boolean isConfigured() {
        return !mBaseUrl.isEmpty() && !mApiKey.isEmpty() && !mModel.isEmpty();
    }
}
