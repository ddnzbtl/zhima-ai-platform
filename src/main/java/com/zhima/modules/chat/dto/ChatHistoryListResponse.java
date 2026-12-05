package com.zhima.modules.chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatHistoryListResponse {
    
    private Long total;
    
    private Integer page;
    
    private Integer size;
    
    private List<SessionInfo> sessions;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SessionInfo {
        private String sessionId;
        private String title;
        private String userId;
        private Integer messageCount;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }
}
