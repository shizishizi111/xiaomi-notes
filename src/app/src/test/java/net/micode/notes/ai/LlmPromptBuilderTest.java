package net.micode.notes.ai;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link LlmPromptBuilder} 单元测试。
 */
public class LlmPromptBuilderTest {

    @Test
    public void build_summarize_includesNoteContent() {
        LlmPromptBuilder builder = new LlmPromptBuilder();
        LlmPromptBuilder.PromptPair pair = builder.build(AiActionType.SUMMARIZE, "周会纪要：完成接口联调与单测");
        assertTrue(pair.getSystemPrompt().contains("摘要"));
        assertTrue(pair.getUserPrompt().contains("完成接口联调与单测"));
    }

    @Test
    public void build_extractTodo_specifiesChecklistFormat() {
        LlmPromptBuilder builder = new LlmPromptBuilder();
        LlmPromptBuilder.PromptPair pair = builder.build(AiActionType.EXTRACT_TODO, "明天买菜，周五交实验报告");
        assertTrue(pair.getSystemPrompt().contains("- [ ] "));
        assertTrue(pair.getUserPrompt().contains("明天买菜"));
    }

    @Test
    public void build_suggestTags_specifiesHashPrefix() {
        LlmPromptBuilder builder = new LlmPromptBuilder();
        LlmPromptBuilder.PromptPair pair = builder.build(AiActionType.SUGGEST_TAGS, "Android 课程实验准备");
        assertTrue(pair.getSystemPrompt().contains("#"));
    }

    @Test
    public void build_truncatesOverlyLongNote() {
        LlmPromptBuilder builder = new LlmPromptBuilder();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6500; i++) {
            sb.append('a');
        }
        LlmPromptBuilder.PromptPair pair = builder.build(AiActionType.POLISH, sb.toString());
        assertEquals("请润色以下便签内容：\n\n".length() + 6000, pair.getUserPrompt().length());
    }

    @Test(expected = IllegalArgumentException.class)
    public void build_emptyContent_throwsException() {
        new LlmPromptBuilder().build(AiActionType.SUMMARIZE, "   ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void build_nullAction_throwsException() {
        new LlmPromptBuilder().build(null, "有效便签内容");
    }
}
