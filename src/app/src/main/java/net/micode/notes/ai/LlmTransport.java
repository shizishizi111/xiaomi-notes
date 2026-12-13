package net.micode.notes.ai;

import java.io.IOException;

/**
 * 大语言模型 HTTP 传输层抽象接口，便于在单元测试中替换为本地桩实现。
 */
public interface LlmTransport {
    /**
     * 发送一次 Chat Completions 请求并返回原始 JSON 响应字符串。
     *
     * @param config       LLM 配置信息
     * @param systemPrompt 系统角色提示词
     * @param userPrompt   用户指令提示词
     * @return 服务端返回的原始 JSON 字符串
     * @throws IOException 网络连接或 HTTP 状态异常时抛出
     */
    String sendChatCompletion(LlmConfig config, String systemPrompt, String userPrompt)
            throws IOException;
}
