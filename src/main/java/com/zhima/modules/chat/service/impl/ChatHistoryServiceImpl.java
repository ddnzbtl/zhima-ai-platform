package com.zhima.modules.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.chat.dto.ChatHistoryListResponse;
import com.zhima.modules.chat.dto.ChatHistorySaveRequest;
import com.zhima.modules.chat.dto.ChatMessageDTO;
import com.zhima.modules.chat.dto.ChatSessionHistoryResponse;
import com.zhima.modules.chat.entity.ChatMessage;
import com.zhima.modules.chat.entity.ChatSession;
import com.zhima.modules.chat.mapper.ChatMessageMapper;
import com.zhima.modules.chat.mapper.ChatSessionMapper;
import com.zhima.modules.chat.service.ChatHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatHistoryServiceImpl implements ChatHistoryService {
    
    private final ChatMessageMapper chatMessageMapper;
    private final ChatSessionMapper chatSessionMapper;
    
    @Override
    public void saveHistory(ChatHistorySaveRequest request) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSessionId(request.getSessionId());
        chatMessage.setUserId(request.getUserId());
        chatMessage.setRole(request.getRole());
        chatMessage.setMessage(request.getMessage());
        chatMessage.setTimestamp(request.getTimestamp() != null ? 
            request.getTimestamp() : LocalDateTime.now());
        
        chatMessageMapper.insert(chatMessage);
        log.info("保存对话历史: sessionId={}, role={}", request.getSessionId(), request.getRole());
    }
    
    @Override
    public ChatHistoryListResponse listHistory(String userId, Integer page, Integer size) {
        // 设置默认值
        if (page == null || page < 1) {
            page = 1;
        }
        if (size == null || size < 1) {
            size = 20;
        }
        
        // 查询该用户的所有会话
        List<ChatSession> sessions = chatSessionMapper.selectList(
            new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getCreateTime)
        );
        
        // 转换为 SessionInfo
        List<ChatHistoryListResponse.SessionInfo> sessionInfos = sessions.stream()
            .map(session -> {
                // 统计每个会话的消息数量
                Long count = chatMessageMapper.selectCount(
                    new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionId, session.getSessionId())
                );
                
                return ChatHistoryListResponse.SessionInfo.builder()
                    .sessionId(session.getSessionId())
                    .title(session.getTitle())
                    .userId(session.getUserId())
                    .messageCount(count.intValue())
                    .createTime(session.getCreateTime())
                    .updateTime(session.getUpdateTime())
                    .build();
            })
            .collect(Collectors.toList());
        
        return ChatHistoryListResponse.builder()
            .total((long) sessions.size())
            .page(page)
            .size(size)
            .sessions(sessionInfos)
            .build();
    }
    
    @Override
    public ChatSessionHistoryResponse getSessionHistory(String sessionId) {
        List<ChatMessage> messages = chatMessageMapper.selectList(
            new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getTimestamp)
        );
        
        List<ChatMessageDTO> history = messages.stream()
            .map(msg -> ChatMessageDTO.builder()
                .role(msg.getRole())
                .message(msg.getMessage())
                .timestamp(msg.getTimestamp())
                .build())
            .collect(Collectors.toList());
        
        return ChatSessionHistoryResponse.builder()
            .sessionId(sessionId)
            .history(history)
            .build();
    }
}
