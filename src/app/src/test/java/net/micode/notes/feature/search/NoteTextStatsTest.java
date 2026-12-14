package net.micode.notes.feature.search;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link NoteTextStats} 单元测试。
 */
public class NoteTextStatsTest {

    @Test
    public void analyze_emptyOrNull_returnsAllZeros() {
        NoteTextStats statsNull = NoteTextStats.analyze(null);
        assertEquals(0, statsNull.getTotalChars());
        assertEquals(0, statsNull.getWordCount());
        assertEquals(0, statsNull.getEstimatedReadingMinutes());

        NoteTextStats statsEmpty = NoteTextStats.analyze("");
        assertEquals(0, statsEmpty.getLineCount());
        assertEquals(0, statsEmpty.getNonWhitespaceChars());
    }

    @Test
    public void analyze_mixedChineseAndEnglish_countsAccurately() {
        NoteTextStats stats = NoteTextStats.analyze("小米便签 MiNotes 2026 测试");
        assertEquals(6, stats.getChineseCharCount());
        assertEquals(2, stats.getEnglishWordCount());
        assertEquals(8, stats.getWordCount());
        assertEquals(1, stats.getLineCount());
        assertEquals(1, stats.getEstimatedReadingMinutes());
    }

    @Test
    public void analyze_checklistLines_computesProgress() {
        String content = "\u221A 完成静态检查\n\u25A1 补充单元测试\n\u25A1 提交仓库";
        NoteTextStats stats = NoteTextStats.analyze(content);
        assertEquals(3, stats.getLineCount());
        assertEquals(1, stats.getChecklistDone());
        assertEquals(3, stats.getChecklistTotal());
        assertTrue(stats.formatSummary().contains("待办 1/3"));
    }

    @Test
    public void analyze_longContent_scalesReadingMinutes() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 650; i++) {
            sb.append('字');
        }
        NoteTextStats stats = NoteTextStats.analyze(sb.toString());
        assertEquals(3, stats.getEstimatedReadingMinutes());
    }
}
