package net.micode.notes.ai;

import java.util.EnumMap;
import java.util.Map;

/**
 * 大模型提示词（Prompt）构造器。
 * <p>
 * 为 4 种 AI 便签辅助动作生成结构清晰、输出格式受控的系统指令与用户输入提示词。
 */
public final class LlmPromptBuilder {
    private static final int MAX_INPUT_CHARS = 6000;
    private static final Map<AiActionType, String> SYSTEM_PROMPTS =
            new EnumMap<AiActionType, String>(AiActionType.class);
    private static final Map<AiActionType, String> USER_PREFIXES =
            new EnumMap<AiActionType, String>(AiActionType.class);

    static {
        SYSTEM_PROMPTS.put(AiActionType.SUMMARIZE,
                "你是小米便签的智能笔记助手。请用简明中文提炼核心要点，"
                        + "输出不超过 4 条要点或一段 120 字以内的摘要，不要输出多余寒暄。");
        SYSTEM_PROMPTS.put(AiActionType.POLISH,
                "你是专业的中文文案编辑。请在不改变原意的前提下，优化便签的语句流畅度、"
                        + "条理性和标点规范，直接输出润色后的正文。");
        SYSTEM_PROMPTS.put(AiActionType.EXTRACT_TODO,
                "你是高效的时间管理助手。请从便签中提取可执行待办事项，"
                        + "每行输出一条，格式严格以 \"- [ ] \" 开头，不要输出额外解释。");
        SYSTEM_PROMPTS.put(AiActionType.SUGGEST_TAGS,
                "你是知识分类助手。请根据便签主题推荐 2 到 4 个简短中文或英文标签，"
                        + "每个标签以 # 开头并以空格分隔（例如：#工作 #会议纪要），不要输出其他文字。");

        USER_PREFIXES.put(AiActionType.SUMMARIZE, "请总结以下便签内容：\n\n");
        USER_PREFIXES.put(AiActionType.POLISH, "请润色以下便签内容：\n\n");
        USER_PREFIXES.put(AiActionType.EXTRACT_TODO, "请从以下便签提取待办清单：\n\n");
        USER_PREFIXES.put(AiActionType.SUGGEST_TAGS, "请为以下便签推荐标签：\n\n");
    }

    /**
     * 提示词对（系统角色指令 + 用户正文指令）。
     */
    public static final class PromptPair {
        private final String mSystemPrompt;
        private final String mUserPrompt;

        /**
         * 构造提示词对。
         *
         * @param systemPrompt 系统角色提示词
         * @param userPrompt   用户消息提示词
         */
        public PromptPair(String systemPrompt, String userPrompt) {
            this.mSystemPrompt = systemPrompt;
            this.mUserPrompt = userPrompt;
        }

        /**
         * 获取系统提示词。
         *
         * @return 系统提示词文本
         */
        public String getSystemPrompt() {
            return mSystemPrompt;
        }

        /**
         * 获取用户提示词。
         *
         * @return 用户提示词文本
         */
        public String getUserPrompt() {
            return mUserPrompt;
        }
    }

    /**
     * 根据指定 AI 操作类型与便签正文构建提示词对。
     *
     * @param action      目标 AI 操作枚举
     * @param noteContent 便签原始正文
     * @return 构建完毕的 {@link PromptPair}
     */
    public PromptPair build(AiActionType action, String noteContent) {
        if (action == null) {
            throw new IllegalArgumentException("AI action must not be null");
        }
        String sanitized = sanitizeContent(noteContent);
        String sys = SYSTEM_PROMPTS.get(action);
        String prefix = USER_PREFIXES.get(action);
        if (sys == null || prefix == null) {
            throw new IllegalArgumentException("Unsupported AI action: " + action);
        }
        return new PromptPair(sys, prefix + sanitized);
    }

    private String sanitizeContent(String noteContent) {
        String sanitized = noteContent == null ? "" : noteContent.trim();
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("便签正文不能为空");
        }
        if (sanitized.length() > MAX_INPUT_CHARS) {
            return sanitized.substring(0, MAX_INPUT_CHARS);
        }
        return sanitized;
    }
}
