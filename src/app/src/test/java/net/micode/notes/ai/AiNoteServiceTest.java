package net.micode.notes.ai;

import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link AiNoteService} 与 {@link LlmConfig} 单元测试（使用 Mock {@link LlmTransport}）。
 */
public class AiNoteServiceTest {

    @Test
    public void config_normalizesBaseUrlAndChecksConfigured() {
        LlmConfig unconfigured = LlmConfig.createDefault();
        assertFalse(unconfigured.isConfigured());
        assertEquals("https://api.deepseek.com/v1/chat/completions", unconfigured.getChatCompletionsUrl());

        LlmConfig configured = new LlmConfig("https://example.com/v1///", "sk-test-token", "qwen-plus", 15000);
        assertTrue(configured.isConfigured());
        assertEquals("https://example.com/v1", configured.getBaseUrl());
        assertEquals("https://example.com/v1/chat/completions", configured.getChatCompletionsUrl());
    }

    @Test(expected = IllegalStateException.class)
    public void execute_unconfiguredKey_throwsIllegalState() throws IOException {
        AiNoteService service = new AiNoteService(
                (config, sys, usr) -> "{}",
                new LlmPromptBuilder(),
                new LlmResponseParser());
        service.execute(LlmConfig.createDefault(), AiActionType.SUMMARIZE, "测试文本");
    }

    @Test
    public void execute_extractTodo_returnsParsedItems() throws IOException {
        LlmTransport stub = (config, sys, usr) ->
                "{\"choices\":[{\"message\":{\"content\":\"- [ ] 修复通知权限\\n- [ ] 补全单元测试\"}}]}";
        AiNoteService service = new AiNoteService(stub, new LlmPromptBuilder(), new LlmResponseParser());
        LlmConfig cfg = new LlmConfig("https://api.deepseek.com/v1", "sk-mock", "deepseek-chat", 10000);

        AiNoteService.AiResult result = service.execute(cfg, AiActionType.EXTRACT_TODO, "今天要修复通知权限和补全单测");
        assertEquals(AiActionType.EXTRACT_TODO, result.getAction());
        assertEquals(2, result.getTodoItems().size());
        assertEquals("修复通知权限", result.getTodoItems().get(0));
        assertTrue(result.getTags().isEmpty());
    }

    @Test
    public void execute_suggestTags_returnsNormalizedTags() throws IOException {
        LlmTransport stub = (config, sys, usr) ->
                "{\"choices\":[{\"message\":{\"content\":\"#课程实践 #开源软件 #小米便签\"}}]}";
        AiNoteService service = new AiNoteService(stub, new LlmPromptBuilder(), new LlmResponseParser());
        LlmConfig cfg = new LlmConfig("https://api.deepseek.com/v1", "sk-mock", "deepseek-chat", 10000);

        AiNoteService.AiResult result = service.execute(cfg, AiActionType.SUGGEST_TAGS, "小米便签课程实验");
        assertEquals(3, result.getTags().size());
        assertEquals("#课程实践", result.getTags().get(0));
    }

    @Test(expected = IOException.class)
    public void execute_transportFailure_propagatesIoException() throws IOException {
        LlmTransport failing = (config, sys, usr) -> {
            throw new IOException("HTTP 401: Unauthorized");
        };
        AiNoteService service = new AiNoteService(failing, new LlmPromptBuilder(), new LlmResponseParser());
        LlmConfig cfg = new LlmConfig("https://api.deepseek.com/v1", "sk-mock", "deepseek-chat", 10000);
        service.execute(cfg, AiActionType.POLISH, "一段待润色的文字");
    }
}
