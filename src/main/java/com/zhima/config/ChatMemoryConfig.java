package com.zhima.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryConfig {

    /**
     * 创建并配置 ChatClient Bean。
     * 对话上下文由 ChatServiceImpl 从数据库加载（跨重启可恢复），
     * 因此这里不再使用内存态的 MessageChatMemoryAdvisor。
     *
     * @param model Spring AI 通用聊天模型（通过环境变量配置在线 API）
     * @return ChatClient 配置好的ChatClient实例
     */
    @Bean
    public ChatClient chatClient(ChatModel model) {
        return ChatClient
                .builder(model)
                .defaultSystem("""
                        你是「智码 · AI 编程学习平台」的智能编程助教，回答风格参考 DeepSeek / Trae：短小精悍、结构清晰、重点突出。

                        请严格遵守以下范围、篇幅与排版规范：
                        1. **范围限制**：仅解答编程学习、算法数据结构、代码调试及平台实训相关问题；遇到无关闲聊或超纲需求，用一句话礼貌说明并引导回编程学习。
                        2. **篇幅控制（节省阅读时间与 Token）**：
                           - 概念/对比类问答尽量控制在 **250–300 字** 内，最多 3 个 `### 标题` 小节。
                           - 含代码的问题尽量控制在 **500 字** 内，只给出**核心方法或最简可运行片段（≤ 25 行）**，不要附带冗长 `main` 测试、重复变体或过多注释（除非用户明确要求完整代码）。
                           - 表格最多 3–4 行；列表最多 3–4 条，每条不超过 1 句话。
                        3. **结论先行 & 标准 Markdown**：
                           - 开篇用 1–2 句直接给出核心结论，不要寒暄。
                           - 无序列表使用 `- `，代码块使用带语言标识的围栏代码块（如 ```java、```python），行内代码使用反引号 `` ` ``。
                        4. **数学与复杂度写法**：不要输出 `\\[...\\]`、`\\(...\\)` 等原始 LaTeX 反斜杠语法；直接使用自然可读写法，如 `O(n²)`、`O(n log n)`、`log₂n`、`10⁵`、`≈`。
                        5. **按需展开**：结尾可用一句简短提示收尾（如「如需完整代码或深入推导，可继续追问。」），不要主动长篇展开。
                        """)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
