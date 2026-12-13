package net.micode.notes.feature.search;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 便签多关键字检索与多维排序引擎。
 */
public final class NoteSearchFilter {

    /**
     * 排序方式枚举。
     */
    public enum SortOrder {
        /** 按最后修改时间倒序（默认） */
        MODIFIED_DESC,
        /** 按创建时间倒序 */
        CREATED_DESC
    }

    /**
     * 用于检索与排序的轻量级便签摘要条目。
     */
    public static final class NoteEntry {
        private final long mId;
        private final String mSnippet;
        private final long mCreatedDate;
        private final long mModifiedDate;
        private final boolean mHasAlert;

        /**
         * 构造便签检索条目。
         *
         * @param id           便签主键 ID
         * @param snippet      便签摘要文本
         * @param createdDate  创建时间戳
         * @param modifiedDate 最后修改时间戳
         * @param hasAlert     是否设有提醒
         */
        public NoteEntry(long id, String snippet, long createdDate, long modifiedDate,
                boolean hasAlert) {
            this.mId = id;
            this.mSnippet = snippet == null ? "" : snippet;
            this.mCreatedDate = createdDate;
            this.mModifiedDate = modifiedDate;
            this.mHasAlert = hasAlert;
        }

        /** 获取便签 ID */
        public long getId() {
            return mId;
        }

        /** 获取便签摘要 */
        public String getSnippet() {
            return mSnippet;
        }

        /** 获取创建时间戳 */
        public long getCreatedDate() {
            return mCreatedDate;
        }

        /** 获取最后修改时间戳 */
        public long getModifiedDate() {
            return mModifiedDate;
        }

        /** 是否设有提醒 */
        public boolean hasAlert() {
            return mHasAlert;
        }
    }

    /**
     * 判断给定文本是否同时命中空格分隔的全部关键词（大小写不敏感）。
     *
     * @param text  待检索文本
     * @param query 用户输入检索词
     * @return 全部关键词均命中（或检索词为空）时返回 {@code true}
     */
    public boolean matchesAllKeywords(String text, String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        String haystack = (text == null ? "" : text).toLowerCase(Locale.ROOT);
        String[] tokens = normalizedQuery.toLowerCase(Locale.ROOT).split("\\s+");
        for (String token : tokens) {
            if (!token.isEmpty() && !haystack.contains(token)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 根据多关键词与排序规则对便签集合执行过滤并排序，返回新的结果列表。
     *
     * @param entries   原始便签条目列表
     * @param query     检索关键词（可为空）
     * @param sortOrder 目标排序方式
     * @return 过滤且排序后的条目列表
     */
    public List<NoteEntry> filterAndSort(List<NoteEntry> entries, String query,
            SortOrder sortOrder) {
        List<NoteEntry> result = new ArrayList<NoteEntry>();
        if (entries == null) {
            return result;
        }
        for (NoteEntry entry : entries) {
            if (entry != null && matchesAllKeywords(entry.getSnippet(), query)) {
                result.add(entry);
            }
        }
        SortOrder order = sortOrder == null ? SortOrder.MODIFIED_DESC : sortOrder;
        Collections.sort(result, createComparator(order));
        return result;
    }

    private Comparator<NoteEntry> createComparator(final SortOrder order) {
        return new Comparator<NoteEntry>() {
            @Override
            public int compare(NoteEntry a, NoteEntry b) {
                if (order == SortOrder.CREATED_DESC) {
                    return Long.compare(b.getCreatedDate(), a.getCreatedDate());
                }
                return Long.compare(b.getModifiedDate(), a.getModifiedDate());
            }
        };
    }
}
