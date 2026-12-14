package net.micode.notes.feature.search;

/**
 * 便签文本字数统计与阅读时长估算工具类。
 * <p>
 * 统计中文字符数、英文单词数、总字符数（含/不含空白）、行数、清单完成进度以及预计阅读时间，
 * 供编辑页实时统计栏与单元质量验证使用。
 */
public final class NoteTextStats {
    private static final String TAG_CHECKED = "\u221A";
    private static final String TAG_UNCHECKED = "\u25A1";
    private static final int CHARS_PER_MINUTE = 300;

    private final int mChineseCharCount;
    private final int mEnglishWordCount;
    private final int mTotalChars;
    private final int mNonWhitespaceChars;
    private final int mLineCount;
    private final int mChecklistDone;
    private final int mChecklistTotal;

    /**
     * 构造文本统计快照对象。
     *
     * @param chineseCharCount    中文字符数量
     * @param englishWordCount    英文/数字词组数量
     * @param totalChars          总字符数（含空白）
     * @param nonWhitespaceChars  非空白字符数
     * @param lineCount           非空与空行总行数
     * @param checklistDone       已完成清单项数量
     * @param checklistTotal      清单项总数
     */
    public NoteTextStats(int chineseCharCount, int englishWordCount, int totalChars,
            int nonWhitespaceChars, int lineCount, int checklistDone, int checklistTotal) {
        this.mChineseCharCount = chineseCharCount;
        this.mEnglishWordCount = englishWordCount;
        this.mTotalChars = totalChars;
        this.mNonWhitespaceChars = nonWhitespaceChars;
        this.mLineCount = lineCount;
        this.mChecklistDone = checklistDone;
        this.mChecklistTotal = checklistTotal;
    }

    /**
     * 解析便签正文并计算完整文本统计指标。
     *
     * @param content 便签原始正文（可为 {@code null}）
     * @return {@link NoteTextStats} 统计结果对象
     */
    public static NoteTextStats analyze(String content) {
        if (content == null || content.isEmpty()) {
            return new NoteTextStats(0, 0, 0, 0, 0, 0, 0);
        }
        int chinese = 0;
        int nonSpace = 0;
        int englishWords = 0;
        boolean inAsciiWord = false;

        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (!Character.isWhitespace(ch)) {
                nonSpace++;
            }
            if (isChineseCharacter(ch)) {
                chinese++;
                inAsciiWord = false;
            } else if (isAsciiWordChar(ch)) {
                if (!inAsciiWord) {
                    englishWords++;
                    inAsciiWord = true;
                }
            } else {
                inAsciiWord = false;
            }
        }

        String[] lines = content.split("\\r?\\n", -1);
        int[] checklist = countChecklist(lines);
        return new NoteTextStats(
                chinese, englishWords, content.length(), nonSpace, lines.length,
                checklist[0], checklist[1]);
    }

    private static int[] countChecklist(String[] lines) {
        int done = 0;
        int totalTodos = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            if (isCheckedLine(trimmed)) {
                done++;
                totalTodos++;
            } else if (isUncheckedLine(trimmed)) {
                totalTodos++;
            }
        }
        return new int[] { done, totalTodos };
    }

    private static boolean isCheckedLine(String trimmed) {
        return trimmed.startsWith(TAG_CHECKED)
                || trimmed.startsWith("- [x] ")
                || trimmed.startsWith("- [X] ");
    }

    private static boolean isUncheckedLine(String trimmed) {
        return trimmed.startsWith(TAG_UNCHECKED) || trimmed.startsWith("- [ ] ");
    }

    private static boolean isChineseCharacter(char ch) {
        return ch >= '\u4E00' && ch <= '\u9FFF';
    }

    private static boolean isAsciiWordChar(char ch) {
        return (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == '_';
    }

    /** 获取中文字符数量 */
    public int getChineseCharCount() {
        return mChineseCharCount;
    }

    /** 获取英文/数字词数量 */
    public int getEnglishWordCount() {
        return mEnglishWordCount;
    }

    /** 获取总字符数 */
    public int getTotalChars() {
        return mTotalChars;
    }

    /** 获取非空白字符数 */
    public int getNonWhitespaceChars() {
        return mNonWhitespaceChars;
    }

    /** 获取行数 */
    public int getLineCount() {
        return mLineCount;
    }

    /** 获取已完成清单数量 */
    public int getChecklistDone() {
        return mChecklistDone;
    }

    /** 获取清单总项数 */
    public int getChecklistTotal() {
        return mChecklistTotal;
    }

    /**
     * 计算逻辑词数（中文按字计，英文按词计）。
     *
     * @return 逻辑词数
     */
    public int getWordCount() {
        return mChineseCharCount + mEnglishWordCount;
    }

    /**
     * 估算阅读所需分钟数（空文本返回 0，非空至少 1 分钟）。
     *
     * @return 预计阅读分钟数
     */
    public int getEstimatedReadingMinutes() {
        if (mNonWhitespaceChars == 0) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil((double) mNonWhitespaceChars / CHARS_PER_MINUTE));
    }

    /**
     * 生成用于在编辑页顶部展示的紧凑单行统计摘要。
     *
     * @return 格式化统计文本
     */
    public String formatSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("字数 ").append(mNonWhitespaceChars)
                .append("（词 ").append(getWordCount()).append("）")
                .append(" · ").append(mLineCount).append(" 行");
        if (mChecklistTotal > 0) {
            sb.append(" · 待办 ").append(mChecklistDone).append('/').append(mChecklistTotal);
        }
        if (mNonWhitespaceChars > 0) {
            sb.append(" · 约 ").append(getEstimatedReadingMinutes()).append(" 分钟读完");
        }
        return sb.toString();
    }
}
