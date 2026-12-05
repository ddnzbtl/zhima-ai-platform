package com.zhima.modules.chat.service;

import com.zhima.modules.chat.dto.ChatHistoryListResponse;
import com.zhima.modules.chat.dto.ChatHistorySaveRequest;
import com.zhima.modules.chat.dto.ChatSessionHistoryResponse;

public interface ChatHistoryService {
    
    /**
     * 保存对话历史
     */
    void saveHistory(ChatHistorySaveRequest request);
    
    /**
     * 分页查询历史对话
     */
    ChatHistoryListResponse listHistory(String userId, Integer page, Integer size);
    
    /**
     * 查询某会话全部历史
     */
    ChatSessionHistoryResponse getSessionHistory(String sessionId);
}
