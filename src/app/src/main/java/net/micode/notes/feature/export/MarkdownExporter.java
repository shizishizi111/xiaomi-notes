package net.micode.notes.feature.export;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 便签 Markdown 格式导出器。
 * <p>
 * 支持将单条便签或整批便签转换为结构规范的 Markdown 文档，自动将小米便签专有的清单符号
 * （{@code √} / {@code □}）映射为标准 GitHub Flavored Markdown 复选框语法
 * （{@code - [x]} / {@code - [ ]}），并生成安全的文件名。
 */
public final class MarkdownExporter {
    private static final String TAG_CHECKED = "\u221A";
    private static final String TAG_UNCHECKED = "\u25A1";
    private static final int MAX_FILENAME_BASE_LEN = 32;

    /**
     * 待导出的单条便签值对象。
     */
    public static final class NoteRecord {
        private final long mId;
        private final String mContent;
        private final long mModifiedMillis;
        private final boolean mChecklistMode;

        /**
         * 构造待导出便签记录。
         *
         * @param id             便签 ID
         * @param content        便签正文
         * @param modifiedMillis 最后修改时间戳（毫秒）
         * @param checklistMode  是否为清单模式
         */
        public NoteRecord(long id, String content, long modifiedMillis, boolean checklistMode) {
            this.mId = id;
            this.mContent = content == null ? "" : content;
            this.mModifiedMillis = modifiedMillis;
            this.mChecklistMode = checklistMode;
        }

        /** 获取便签 ID */
        public long getId() {
            return mId;
        }

        /** 获取便签正文 */
        public String getContent() {
            return mContent;
        }

        /** 获取修改时间戳 */
        public long getModifiedMillis() {
            return mModifiedMillis;
        }

        /** 是否为清单模式 */
        public boolean isChecklistMode() {
            return mChecklistMode;
        }
    }

    /**
     * 将单条便签格式化为完整的 Markdown 文档字符串。
     *
     * @param record 便签记录
     * @return Markdown 文本内容
     */
    public String formatSingleNote(NoteRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("NoteRecord must not be null");
        }
        String title = extractTitle(record.getContent(), record.getId());
        String formattedTime = formatTimestamp(record.getModifiedMillis());

        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(title).append("\n\n");
        sb.append("> 导出自小米便签 · ID: ").append(record.getId())
                .append(" · 更新时间: ").append(formattedTime).append("\n\n");
        sb.append(convertBodyToMarkdown(record.getContent(), record.isChecklistMode()));
        if (!sb.toString().endsWith("\n")) {
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * 将多条便签合并格式化为一份带目录分隔符的 Markdown 汇总文档。
     *
     * @param records 便签记录列表
     * @return 汇总 Markdown 文档字符串
     */
    public String formatBatchNotes(List<NoteRecord> records) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 小米便签批量导出\n\n");
        if (records == null || records.isEmpty()) {
            sb.append("_暂无可导出的便签内容。_\n");
            return sb.toString();
        }
        sb.append("共包含 ").append(records.size()).append(" 条便签。\n\n---\n\n");
        for (int i = 0; i < records.size(); i++) {
            sb.append(formatSingleNote(records.get(i)));
            if (i < records.size() - 1) {
                sb.append("\n---\n\n");
            }
        }
        return sb.toString();
    }

    /**
     * 根据便签内容首行与 ID 生成合法跨平台 {@code .md} 文件名（过滤路径分隔符与非法字符）。
     *
     * @param record 便签记录
     * @return 安全文件名（以 {@code .md} 结尾）
     */
    public String buildSafeFileName(NoteRecord record) {
        if (record == null) {
            return "note.md";
        }
        String rawTitle = extractTitle(record.getContent(), record.getId());
        String sanitized = rawTitle.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        sanitized = sanitized.replaceAll("^_+|_+$", "");
        if (sanitized.isEmpty()) {
            sanitized = "note";
        }
        if (sanitized.length() > MAX_FILENAME_BASE_LEN) {
            sanitized = sanitized.substring(0, MAX_FILENAME_BASE_LEN);
        }
        return "note_" + record.getId() + "_" + sanitized + ".md";
    }

    private String extractTitle(String content, long id) {
        if (content == null || content.trim().isEmpty()) {
            return "未命名便签_" + id;
        }
        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            String cleaned = stripChecklistMarker(line.trim());
            if (!cleaned.isEmpty()) {
                return cleaned;
            }
        }
        return "未命名便签_" + id;
    }

    private String convertBodyToMarkdown(String content, boolean checklistMode) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String[] lines = content.split("\\r?\\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            sb.append(convertLine(line, checklistMode));
            if (i < lines.length - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private String convertLine(String line, boolean checklistMode) {
        String trimmed = line.trim();
        if (trimmed.startsWith(TAG_CHECKED)) {
            return "- [x] " + trimmed.substring(TAG_CHECKED.length()).trim();
        }
        if (trimmed.startsWith(TAG_UNCHECKED)) {
            return "- [ ] " + trimmed.substring(TAG_UNCHECKED.length()).trim();
        }
        if (checklistMode && !trimmed.isEmpty()) {
            return "- [ ] " + trimmed;
        }
        return line;
    }

    private String stripChecklistMarker(String line) {
        if (line.startsWith(TAG_CHECKED)) {
            return line.substring(TAG_CHECKED.length()).trim();
        }
        if (line.startsWith(TAG_UNCHECKED)) {
            return line.substring(TAG_UNCHECKED.length()).trim();
        }
        return line;
    }

    private String formatTimestamp(long millis) {
        if (millis <= 0) {
            return "未知时间";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        return sdf.format(new Date(millis));
    }
}
