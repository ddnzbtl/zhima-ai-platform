package com.zhima.modules.chat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhima.modules.chat.dto.*;
import reactor.core.publisher.Flux;

public interface ChatService {
    
    /**
     * 发送对话消息（支持流式输出）
     */
    String sendMessage(ChatSendRequest request);
    
    /**
     * 发送对话消息（真正的流式输出）
     */
    Flux<String> sendMessageStream(ChatSendRequest request);
    
    /**
     * 获取会话上下文
     */
    ChatContextResponse getSessionContext(String sessionId);
}
