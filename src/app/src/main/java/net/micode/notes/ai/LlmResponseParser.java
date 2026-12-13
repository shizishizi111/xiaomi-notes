package net.micode.notes.ai;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 大模型响应 JSON 解析与结果规范化工具类。
 */
public final class LlmResponseParser {
    /**
     * 从 OpenAI 兼容的 Chat Completions 响应体中提取助手回复文本。
     *
     * @param responseBody HTTP 响应体 JSON 字符串
     * @return 去除首尾空白后的回复内容
     */
    public String parseContent(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            throw new IllegalArgumentException("模型返回内容为空");
        }
        try {
            JSONObject root = new JSONObject(responseBody);
            throwIfErrorPresent(root, responseBody);
            return extractFirstChoiceContent(root);
        } catch (JSONException e) {
            throw new IllegalStateException("响应 JSON 解析失败: " + e.getMessage(), e);
        }
    }

    private void throwIfErrorPresent(JSONObject root, String fallback) {
        if (!root.has("error")) {
            return;
        }
        JSONObject errorObj = root.optJSONObject("error");
        String errMsg = errorObj != null
                ? errorObj.optString("message", fallback)
                : root.optString("error", "未知接口错误");
        throw new IllegalStateException("模型接口报错: " + errMsg);
    }

    private String extractFirstChoiceContent(JSONObject root) throws JSONException {
        JSONArray choices = root.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            throw new IllegalStateException("响应中缺少 choices 字段");
        }
        JSONObject firstChoice = choices.getJSONObject(0);
        JSONObject message = firstChoice.optJSONObject("message");
        String content = message != null
                ? message.optString("content", "")
                : firstChoice.optString("text", "");
        String trimmed = content.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalStateException("模型生成结果为空");
        }
        return trimmed;
    }

    /**
     * 将模型返回的待办清单文本解析为规范化的待办条目列表（去除列表前缀符号）。
     *
     * @param rawOutput 模型输出的待办文本
     * @return 提取出的纯文本待办条目列表
     */
    public List<String> parseTodoItems(String rawOutput) {
        List<String> items = new ArrayList<String>();
        if (rawOutput == null || rawOutput.trim().isEmpty()) {
            return items;
        }
        String[] lines = rawOutput.split("\\r?\\n");
        for (String line : lines) {
            String cleaned = cleanTodoPrefix(line.trim());
            if (!cleaned.isEmpty()) {
                items.add(cleaned);
            }
        }
        return items;
    }

    private String cleanTodoPrefix(String line) {
        String s = line;
        if (s.startsWith("- [ ] ") || s.startsWith("* [ ] ")) {
            s = s.substring(6).trim();
        } else if (s.startsWith("- [x] ") || s.startsWith("- [X] ")) {
            s = s.substring(6).trim();
        } else if (s.startsWith("- ") || s.startsWith("* ")) {
            s = s.substring(2).trim();
        } else if (s.matches("^\\d+[.、)]\\s+.*")) {
            s = s.replaceFirst("^\\d+[.、)]\\s+", "").trim();
        }
        return s;
    }

    /**
     * 从模型返回文本中解析并去重 {@code #标签} 列表。
     *
     * @param rawOutput 模型输出的标签文本
     * @return 规范化后的标签名称列表（保留 {@code #} 前缀）
     */
    public List<String> parseTags(String rawOutput) {
        Set<String> tags = new LinkedHashSet<String>();
        if (rawOutput == null || rawOutput.trim().isEmpty()) {
            return new ArrayList<String>();
        }
        String[] tokens = rawOutput.replace('，', ' ').replace(',', ' ').split("\\s+");
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String tag = trimmed.startsWith("#") ? trimmed : "#" + trimmed;
            if (tag.length() > 1) {
                tags.add(tag);
            }
        }
        return new ArrayList<String>(tags);
    }
}
