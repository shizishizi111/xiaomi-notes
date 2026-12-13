package net.micode.notes.feature.tag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 便签标签（{@code #标签}）解析、规范化与分类筛选工具类。
 */
public final class NoteTagManager {
    private static final Pattern TAG_PATTERN =
            Pattern.compile("(?:^|\\s)(#[\\p{L}\\p{N}_-]{1,24})");

    private NoteTagManager() {
    }

    /**
     * 从便签正文中提取并去重所有合法的 {@code #标签}（保留出现顺序）。
     *
     * @param content 便签正文
     * @return 提取到的标签列表
     */
    public static List<String> extractTags(String content) {
        Set<String> tags = new LinkedHashSet<String>();
        if (content == null || content.trim().isEmpty()) {
            return new ArrayList<String>();
        }
        Matcher matcher = TAG_PATTERN.matcher(content);
        while (matcher.find()) {
            tags.add(matcher.group(1));
        }
        return new ArrayList<String>(tags);
    }

    /**
     * 规范化单个标签字符串：去除首尾与内部空白并确保带有 {@code #} 前缀。
     *
     * @param rawTag 原始输入标签
     * @return 规范化后的标签；若无效返回空字符串
     */
    public static String normalizeTag(String rawTag) {
        if (rawTag == null) {
            return "";
        }
        String cleaned = rawTag.trim().replaceAll("\\s+", "");
        if (cleaned.isEmpty()) {
            return "";
        }
        String withHash = cleaned.startsWith("#") ? cleaned : "#" + cleaned;
        return withHash.length() > 1 ? withHash : "";
    }

    /**
     * 将一批推荐或用户输入标签追加至便签正文末尾（自动过滤已存在的重复标签）。
     *
     * @param content 原始便签正文
     * @param newTags 待追加标签集合
     * @return 更新后的完整正文
     */
    public static String appendTags(String content, Collection<String> newTags) {
        String base = content == null ? "" : content.trim();
        if (newTags == null || newTags.isEmpty()) {
            return base;
        }
        Set<String> existingLower = new LinkedHashSet<String>();
        for (String t : extractTags(base)) {
            existingLower.add(t.toLowerCase(Locale.ROOT));
        }

        StringBuilder toAppend = new StringBuilder();
        for (String candidate : newTags) {
            String normalized = normalizeTag(candidate);
            if (!normalized.isEmpty() && existingLower.add(normalized.toLowerCase(Locale.ROOT))) {
                if (toAppend.length() > 0) {
                    toAppend.append(' ');
                }
                toAppend.append(normalized);
            }
        }
        if (toAppend.length() == 0) {
            return base;
        }
        return base.isEmpty() ? toAppend.toString() : base + "\n" + toAppend.toString();
    }

    /**
     * 从便签正文中移除指定标签，并清理多余的空行或空白。
     *
     * @param content      原始便签正文
     * @param targetRawTag 待移除标签
     * @return 移除后的正文
     */
    public static String removeTag(String content, String targetRawTag) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String normalized = normalizeTag(targetRawTag);
        if (normalized.isEmpty()) {
            return content;
        }
        String escaped = Pattern.quote(normalized);
        String updated = content.replaceAll("(?i)(^|\\s)" + escaped + "(?=\\s|$)", "$1");
        return updated.replaceAll("[ \\t]+\\n", "\n").replaceAll("\\n{3,}", "\n\n").trim();
    }

    /**
     * 判断便签内容是否包含目标标签（忽略大小写）。
     *
     * @param content      便签正文
     * @param targetRawTag 目标标签
     * @return 包含该标签返回 {@code true}
     */
    public static boolean containsTag(String content, String targetRawTag) {
        String target = normalizeTag(targetRawTag).toLowerCase(Locale.ROOT);
        if (target.isEmpty()) {
            return false;
        }
        for (String tag : extractTags(content)) {
            if (tag.toLowerCase(Locale.ROOT).equals(target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 汇总多条便签中出现过的全部唯一标签集合。
     *
     * @param contents 多条便签正文集合
     * @return 去重后的标签列表
     */
    public static List<String> collectAllUniqueTags(Collection<String> contents) {
        Set<String> unique = new LinkedHashSet<String>();
        if (contents == null) {
            return new ArrayList<String>();
        }
        for (String content : contents) {
            unique.addAll(extractTags(content));
        }
        return new ArrayList<String>(unique);
    }
}
