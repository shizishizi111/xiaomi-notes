package net.micode.notes.feature.tag;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link NoteTagManager} 单元测试。
 */
public class NoteTagManagerTest {

    @Test
    public void extractTags_findsChineseAndEnglishTagsDeduplicated() {
        String text = "今天完成 #软件工程 实验报告\n以及 #Android 开发 #软件工程";
        List<String> tags = NoteTagManager.extractTags(text);
        assertEquals(2, tags.size());
        assertEquals("#软件工程", tags.get(0));
        assertEquals("#Android", tags.get(1));
    }

    @Test
    public void normalizeTag_handlesWhitespaceAndMissingHash() {
        assertEquals("#学习", NoteTagManager.normalizeTag(" 学习 "));
        assertEquals("#待办", NoteTagManager.normalizeTag(" #待办 "));
        assertEquals("", NoteTagManager.normalizeTag("   "));
        assertEquals("", NoteTagManager.normalizeTag("#"));
    }

    @Test
    public void appendTags_skipsDuplicatesCaseInsensitively() {
        String updated = NoteTagManager.appendTags(
                "周会笔记 #Work",
                Arrays.asList("work", "重点", "#复盘"));
        assertTrue(updated.contains("#Work"));
        assertTrue(updated.contains("#重点"));
        assertTrue(updated.contains("#复盘"));
        assertEquals(3, NoteTagManager.extractTags(updated).size());
    }

    @Test
    public void removeTag_andContainsTag_workProperly() {
        String text = "整理实验材料\n#课程 #实验";
        assertTrue(NoteTagManager.containsTag(text, "课程"));
        String after = NoteTagManager.removeTag(text, "#课程");
        assertFalse(NoteTagManager.containsTag(after, "#课程"));
        assertTrue(NoteTagManager.containsTag(after, "#实验"));
    }

    @Test
    public void collectAllUniqueTags_mergesAcrossNotes() {
        List<String> all = NoteTagManager.collectAllUniqueTags(Arrays.asList(
                "便签一 #学习 #Java",
                "便签二 #Java #生活"));
        assertEquals(3, all.size());
        assertEquals(Arrays.asList("#学习", "#Java", "#生活"), all);
    }
}
