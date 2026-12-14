package net.micode.notes.ai;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link LlmResponseParser} 单元测试。
 */
public class LlmResponseParserTest {

    @Test
    public void parseContent_validOpenAiResponse_extractsTrimmedContent() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  这是总结摘要  \"}}]}";
        String result = new LlmResponseParser().parseContent(json);
        assertEquals("这是总结摘要", result);
    }

    @Test(expected = IllegalStateException.class)
    public void parseContent_errorPayload_throwsDescriptiveException() {
        String json = "{\"error\":{\"message\":\"Invalid API key\"}}";
        new LlmResponseParser().parseContent(json);
    }

    @Test(expected = IllegalStateException.class)
    public void parseContent_malformedJson_throwsException() {
        new LlmResponseParser().parseContent("{bad json");
    }

    @Test
    public void parseTodoItems_stripsCommonBulletPrefixes() {
        String raw = "- [ ] 提交实验代码\n* [ ] 撰写质量报告\n1. 准备汇报PPT\n- 单元测试验收\n\n";
        List<String> items = new LlmResponseParser().parseTodoItems(raw);
        assertEquals(4, items.size());
        assertEquals("提交实验代码", items.get(0));
        assertEquals("撰写质量报告", items.get(1));
        assertEquals("准备汇报PPT", items.get(2));
        assertEquals("单元测试验收", items.get(3));
    }

    @Test
    public void parseTags_normalizesAndDeduplicatesTags() {
        String raw = "#工作 学习，#开发 #工作,  #Android ";
        List<String> tags = new LlmResponseParser().parseTags(raw);
        assertEquals(4, tags.size());
        assertTrue(tags.contains("#工作"));
        assertTrue(tags.contains("#学习"));
        assertTrue(tags.contains("#开发"));
        assertTrue(tags.contains("#Android"));
    }
}
