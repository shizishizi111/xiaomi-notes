package net.micode.notes.feature.export;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link MarkdownExporter} 单元测试。
 */
public class MarkdownExporterTest {

    @Test
    public void formatSingleNote_convertsChecklistSymbolsToGfm() {
        MarkdownExporter exporter = new MarkdownExporter();
        MarkdownExporter.NoteRecord record = new MarkdownExporter.NoteRecord(
                12L,
                "\u221A 购买牛奶\n\u25A1 完成实验报告",
                1700000000000L,
                true);

        String md = exporter.formatSingleNote(record);
        assertTrue(md.startsWith("# 购买牛奶"));
        assertTrue(md.contains("- [x] 购买牛奶"));
        assertTrue(md.contains("- [ ] 完成实验报告"));
    }

    @Test
    public void formatBatchNotes_emptyList_outputsPlaceholder() {
        MarkdownExporter exporter = new MarkdownExporter();
        String md = exporter.formatBatchNotes(Collections.<MarkdownExporter.NoteRecord>emptyList());
        assertTrue(md.contains("暂无可导出"));
    }

    @Test
    public void formatBatchNotes_multipleNotes_separatesWithHorizontalRule() {
        MarkdownExporter exporter = new MarkdownExporter();
        String md = exporter.formatBatchNotes(Arrays.asList(
                new MarkdownExporter.NoteRecord(1L, "第一条", 1000L, false),
                new MarkdownExporter.NoteRecord(2L, "第二条", 2000L, false)));
        assertTrue(md.contains("共包含 2 条便签"));
        assertTrue(md.contains("\n---\n"));
        assertTrue(md.contains("# 第一条"));
        assertTrue(md.contains("# 第二条"));
    }

    @Test
    public void buildSafeFileName_stripsIllegalChars() {
        MarkdownExporter exporter = new MarkdownExporter();
        MarkdownExporter.NoteRecord record = new MarkdownExporter.NoteRecord(
                5L, "计划: /测试*?<文件>|名", 1000L, false);
        String name = exporter.buildSafeFileName(record);
        assertTrue(name.startsWith("note_5_"));
        assertTrue(name.endsWith(".md"));
        assertFalse(name.contains("/"));
        assertFalse(name.contains(":"));
        assertFalse(name.contains("*"));
        assertEquals("note_5_计划_测试_文件_名.md", name);
    }
}
