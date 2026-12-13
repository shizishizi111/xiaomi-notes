package net.micode.notes.feature.search;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link NoteSearchFilter} 单元测试。
 */
public class NoteSearchFilterTest {

    @Test
    public void matchesAllKeywords_multiKeywordCaseInsensitive_works() {
        NoteSearchFilter filter = new NoteSearchFilter();
        assertTrue(filter.matchesAllKeywords("Android 软件工程实验 #学习", "android 实验"));
        assertFalse(filter.matchesAllKeywords("Android 软件工程实验", "android 物理"));
        assertTrue(filter.matchesAllKeywords("任意内容", "   "));
    }

    @Test
    public void filterAndSort_modifiedDesc_ordersByLatestModified() {
        NoteSearchFilter filter = new NoteSearchFilter();
        List<NoteSearchFilter.NoteEntry> input = Arrays.asList(
                new NoteSearchFilter.NoteEntry(1L, "周会纪要 Android", 100L, 200L, false),
                new NoteSearchFilter.NoteEntry(2L, "购物清单", 300L, 400L, false),
                new NoteSearchFilter.NoteEntry(3L, "Android 构建修复", 150L, 500L, true));

        List<NoteSearchFilter.NoteEntry> res = filter.filterAndSort(
                input, "android", NoteSearchFilter.SortOrder.MODIFIED_DESC);
        assertEquals(2, res.size());
        assertEquals(3L, res.get(0).getId());
        assertEquals(1L, res.get(1).getId());
    }

    @Test
    public void filterAndSort_createdDesc_ordersByLatestCreated() {
        NoteSearchFilter filter = new NoteSearchFilter();
        List<NoteSearchFilter.NoteEntry> input = Arrays.asList(
                new NoteSearchFilter.NoteEntry(1L, "便签A", 100L, 500L, false),
                new NoteSearchFilter.NoteEntry(2L, "便签B", 300L, 200L, false));

        List<NoteSearchFilter.NoteEntry> res = filter.filterAndSort(
                input, "", NoteSearchFilter.SortOrder.CREATED_DESC);
        assertEquals(2, res.size());
        assertEquals(2L, res.get(0).getId());
        assertEquals(1L, res.get(1).getId());
    }
}
