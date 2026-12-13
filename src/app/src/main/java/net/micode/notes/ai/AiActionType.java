package net.micode.notes.ai;

/**
 * AI 智能便签助手支持的操作类型枚举。
 */
public enum AiActionType {
    /** 生成便签内容摘要 */
    SUMMARIZE("一键生成摘要"),
    /** 润色并优化便签表达 */
    POLISH("智能文本润色"),
    /** 从便签正文提取待办清单项 */
    EXTRACT_TODO("提取待办清单"),
    /** 根据正文语义推荐分类标签 */
    SUGGEST_TAGS("智能推荐标签");

    private final String mDisplayName;

    AiActionType(String displayName) {
        this.mDisplayName = displayName;
    }

    /**
     * 获取用于界面展示的中文功能名称。
     *
     * @return 中文操作标题
     */
    public String getDisplayName() {
        return mDisplayName;
    }
}
