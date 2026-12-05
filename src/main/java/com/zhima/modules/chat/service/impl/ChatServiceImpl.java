package com.zhima.modules.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhima.modules.chat.dto.ChatContextResponse;
import com.zhima.modules.chat.dto.ChatMessageDTO;
import com.zhima.modules.chat.dto.ChatSendRequest;
import com.zhima.modules.chat.entity.ChatMessage;
import com.zhima.modules.chat.entity.ChatSession;
import com.zhima.modules.chat.mapper.ChatMessageMapper;
import com.zhima.modules.chat.mapper.ChatSessionMapper;
import com.zhima.modules.chat.service.ChatHistoryService;
import com.zhima.modules.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    /** 参与上下文的历史消息条数上限 */
    private static final int MAX_CONTEXT_MESSAGES = 20;

    /** AI 服务不可用时的统一提示（单行，避免破坏 SSE 协议） */
    public static final String AI_UNAVAILABLE_MESSAGE =
            "⚠️ AI 服务暂时不可用，请检查在线 API 配置与 AI_API_KEY 环境变量。其余功能不受影响。";

    private final ChatClient chatClient;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatHistoryService chatHistoryService;

    @Override
    @Transactional
    public String sendMessage(ChatSendRequest request) {
        PreparedChat prepared = prepare(request);

        try {
            String aiResponse = chatClient.prompt()
                    .messages(prepared.context)
                    .call()
                    .content();

            if (aiResponse == null || aiResponse.isBlank()) {
                aiResponse = "（模型没有返回内容，请稍后重试）";
            }
            saveAssistantMessage(prepared.sessionId, prepared.userId, aiResponse);
            return aiResponse;
        } catch (Exception e) {
            log.warn("AI 服务调用失败（非流式）: {}", e.getMessage());
            throw new IllegalStateException(AI_UNAVAILABLE_MESSAGE, e);
        }
    }

    @Override
    public Flux<String> sendMessageStream(ChatSendRequest request) {
        PreparedChat prepared = prepare(request);

        StringBuilder fullResponse = new StringBuilder();

        return chatClient.prompt()
                .messages(prepared.context)
                .stream()
                .content()
                .doOnNext(fullResponse::append)
                .doOnComplete(() -> {
                    if (fullResponse.length() > 0) {
                        saveAssistantMessage(prepared.sessionId, prepared.userId, fullResponse.toString());
                        log.info("流式传输完成，已保存完整回复，长度={}", fullResponse.length());
                    }
                })
                .onErrorResume(e -> {
                    log.warn("AI 服务调用失败（流式）: {}", e.getMessage());
                    return Flux.just(AI_UNAVAILABLE_MESSAGE);
                });
    }

    @Override
    public ChatContextResponse getSessionContext(String sessionId) {
        // 从数据库中获取会话历史消息
        List<ChatMessage> history = getChatHistory(sessionId);

        List<ChatMessageDTO> messageDTOs = history.stream()
                .map(msg -> ChatMessageDTO.builder()
                        .role(msg.getRole())
                        .message(msg.getMessage())
                        .timestamp(msg.getTimestamp())
                        .build())
                .collect(Collectors.toList());

        return ChatContextResponse.builder()
                .sessionId(sessionId)
                .history(messageDTOs)
                .build();
    }

    /**
     * 校验请求、确保会话存在、保存用户消息。
     * 注意：保存用户消息前先读取历史，保证上下文是"本轮之前"的消息。
     */
    private PreparedChat prepare(ChatSendRequest request) {
        String userId = request.getUserId();
        String userMessage = request.getMessage();
        if (userId == null || userId.isBlank()) {
            throw new IllegalStateException("未登录，无法发送消息");
        }
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }

        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
        }

        getOrCreateSession(sessionId, userId, userMessage);

        // 先加载历史，再保存本轮用户消息，避免把本轮消息重复放入上下文
        List<Message> context = buildContext(sessionId, userMessage);
        saveUserMessage(sessionId, userId, userMessage);

        PreparedChat prepared = new PreparedChat();
        prepared.sessionId = sessionId;
        prepared.userId = userId;
        prepared.userMessage = userMessage;
        prepared.context = context;
        return prepared;
    }

    private ChatSession getOrCreateSession(String sessionId, String userId, String userMessage) {
        ChatSession session = chatSessionMapper.selectOne(
                new LambdaQueryWrapper<ChatSession>()
                        .eq(ChatSession::getSessionId, sessionId));

        if (session == null) {
            session = new ChatSession();
            session.setSessionId(sessionId);
            session.setUserId(userId);
            session.setTitle(userMessage.substring(0, Math.min(50, userMessage.length())));
            chatSessionMapper.insert(session);
            log.info("创建新会话: {}", sessionId);
            return session;
        }

        // 会话归属校验，防止拿到别人的 sessionId 继续对话
        if (session.getUserId() != null && !session.getUserId().equals(userId)) {
            throw new IllegalArgumentException("无权访问该会话");
        }
        return session;
    }

    /**
     * 基于数据库历史构建上下文（跨重启仍然有效）
     */
    private List<Message> buildContext(String sessionId, String userMessage) {
        List<ChatMessage> history = getChatHistory(sessionId);
        List<Message> messages = new ArrayList<>(history.size() + 1);
        for (ChatMessage msg : history) {
            if (msg.getMessage() == null || msg.getMessage().isEmpty()) {
                continue;
            }
            if ("assistant".equalsIgnoreCase(msg.getRole())) {
                messages.add(new AssistantMessage(msg.getMessage()));
            } else {
                messages.add(new UserMessage(msg.getMessage()));
            }
        }
        messages.add(new UserMessage(userMessage));
        return messages;
    }

    /**
     * 保存用户消息
     */
    private void saveUserMessage(String sessionId, String userId, String message) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSessionId(sessionId);
        chatMessage.setUserId(userId);
        chatMessage.setRole("user");
        chatMessage.setMessage(message);
        chatMessage.setTimestamp(LocalDateTime.now());
        chatMessageMapper.insert(chatMessage);
    }

    /**
     * 保存AI助手消息
     */
    private void saveAssistantMessage(String sessionId, String userId, String message) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSessionId(sessionId);
        chatMessage.setUserId(userId);
        chatMessage.setRole("assistant");
        chatMessage.setMessage(message);
        chatMessage.setTimestamp(LocalDateTime.now());
        chatMessageMapper.insert(chatMessage);
    }

    /**
     * 获取最近 N 条历史消息，并按时间正序返回。
     * 先倒序取最近 N 条，再反转，避免 LIMIT 取到最早的 N 条。
     */
    private List<ChatMessage> getChatHistory(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return Collections.emptyList();
        }
        List<ChatMessage> recent = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionId, sessionId)
                        .orderByDesc(ChatMessage::getTimestamp)
                        .last("LIMIT " + MAX_CONTEXT_MESSAGES));
        Collections.reverse(recent);
        return recent;
    }

    /** 单次对话的预处理结果 */
    private static class PreparedChat {
        private String sessionId;
        private String userId;
        private String userMessage;
        private List<Message> context;
    }
}
