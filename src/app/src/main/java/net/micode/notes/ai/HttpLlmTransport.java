package net.micode.notes.ai;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 基于标准 {@link HttpURLConnection} 的 OpenAI 兼容 HTTPS 客户端实现。
 */
public class HttpLlmTransport implements LlmTransport {
    private static final int HTTP_OK_MAX = 299;

    /**
     * 构建符合 OpenAI Chat Completions 规范的 JSON 请求体。
     *
     * @param model        模型名称
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户提示词
     * @return 序列化后的 JSON 字符串
     */
    public String buildRequestPayload(String model, String systemPrompt, String userPrompt) {
        try {
            JSONObject root = new JSONObject();
            root.put("model", model);
            root.put("temperature", 0.3);

            JSONArray messages = new JSONArray();
            JSONObject sysMsg = new JSONObject();
            sysMsg.put("role", "system");
            sysMsg.put("content", systemPrompt);
            messages.put(sysMsg);

            JSONObject usrMsg = new JSONObject();
            usrMsg.put("role", "user");
            usrMsg.put("content", userPrompt);
            messages.put(usrMsg);

            root.put("messages", messages);
            return root.toString();
        } catch (JSONException e) {
            throw new IllegalStateException("构造请求 JSON 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 向配置的大模型接口发送 POST 请求并读取完整响应体。
     *
     * @param config       LLM 配置对象
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户提示词
     * @return 服务端响应体 JSON 字符串
     * @throws IOException 网络异常或服务端返回非 2xx 状态码时抛出
     */
    @Override
    public String sendChatCompletion(LlmConfig config, String systemPrompt, String userPrompt)
            throws IOException {
        URL url = new URL(config.getChatCompletionsUrl());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(config.getTimeoutMs());
        conn.setReadTimeout(config.getTimeoutMs());
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());

        byte[] bodyBytes = buildRequestPayload(config.getModel(), systemPrompt, userPrompt)
                .getBytes(StandardCharsets.UTF_8);
        try {
            try (OutputStream out = conn.getOutputStream()) {
                out.write(bodyBytes);
            }
            int code = conn.getResponseCode();
            String responseText;
            try (InputStream stream = code <= HTTP_OK_MAX
                    ? conn.getInputStream()
                    : conn.getErrorStream()) {
                responseText = readStream(stream);
            }
            if (code < 200 || code > HTTP_OK_MAX) {
                throw new IOException("HTTP " + code + ": " + responseText);
            }
            return responseText;
        } finally {
            conn.disconnect();
        }
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            while (line != null) {
                sb.append(line).append('\n');
                line = reader.readLine();
            }
        }
        return sb.toString();
    }
}
