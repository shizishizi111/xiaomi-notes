package net.micode.notes.ai;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * AI 智能便签助手核心应用服务。
 * <p>
 * 协调参数校验、提示词构建（{@link LlmPromptBuilder}）、传输层请求（{@link LlmTransport}）
 * 与响应解析（{@link LlmResponseParser}），向外提供统一的同步调用入口。
 */
public class AiNoteService {
    private final LlmTransport mTransport;
    private final LlmPromptBuilder mPromptBuilder;
    private final LlmResponseParser mResponseParser;

    /**
     * AI 操作结构化执行结果。
     */
    public static final class AiResult {
        private final AiActionType mAction;
        private final String mRawText;
        private final List<String> mTodoItems;
        private final List<String> mTags;

        /**
         * 构造 AI 执行结果。
         *
         * @param action    操作类型
         * @param rawText   模型返回的文本内容
         * @param todoItems 解析出的待办条目列表
         * @param tags      解析出的推荐标签列表
         */
        public AiResult(AiActionType action, String rawText,
                List<String> todoItems, List<String> tags) {
            this.mAction = action;
            this.mRawText = rawText;
            this.mTodoItems = Collections.unmodifiableList(todoItems);
            this.mTags = Collections.unmodifiableList(tags);
        }

        /** 获取本次执行的操作类型 */
        public AiActionType getAction() {
            return mAction;
        }

        /** 获取模型输出的纯文本 */
        public String getRawText() {
            return mRawText;
        }

        /** 获取提取出的待办条目集合 */
        public List<String> getTodoItems() {
            return mTodoItems;
        }

        /** 获取推荐标签集合 */
        public List<String> getTags() {
            return mTags;
        }
    }

    /**
     * 默认构造方法，使用标准 {@link HttpLlmTransport}。
     */
    public AiNoteService() {
        this(new HttpLlmTransport(), new LlmPromptBuilder(), new LlmResponseParser());
    }

    /**
     * 依赖注入构造方法，支持在单元测试中传入自定义 {@link LlmTransport} 桩对象。
     *
     * @param transport      HTTP 传输实现
     * @param promptBuilder  提示词构造器
     * @param responseParser 响应解析器
     */
    public AiNoteService(LlmTransport transport, LlmPromptBuilder promptBuilder,
            LlmResponseParser responseParser) {
        if (transport == null || promptBuilder == null || responseParser == null) {
            throw new IllegalArgumentException("AiNoteService dependencies must not be null");
        }
        this.mTransport = transport;
        this.mPromptBuilder = promptBuilder;
        this.mResponseParser = responseParser;
    }

    /**
     * 执行指定的 AI 便签处理任务。
     *
     * @param config      大模型接入配置
     * @param action      目标 AI 动作
     * @param noteContent 当前便签正文内容
     * @return 结构化 {@link AiResult}
     * @throws IOException 请求网络失败或配置未完成时抛出
     */
    public AiResult execute(LlmConfig config, AiActionType action, String noteContent)
            throws IOException {
        if (config == null || !config.isConfigured()) {
            throw new IllegalStateException("请先在设置中配置大语言模型 API Key");
        }
        LlmPromptBuilder.PromptPair prompt = mPromptBuilder.build(action, noteContent);
        String responseJson = mTransport.sendChatCompletion(
                config, prompt.getSystemPrompt(), prompt.getUserPrompt());
        String content = mResponseParser.parseContent(responseJson);

        List<String> todos = action == AiActionType.EXTRACT_TODO
                ? mResponseParser.parseTodoItems(content)
                : Collections.<String>emptyList();
        List<String> tags = action == AiActionType.SUGGEST_TAGS
                ? mResponseParser.parseTags(content)
                : Collections.<String>emptyList();
        return new AiResult(action, content, todos, tags);
    }
}
